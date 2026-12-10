package com.cinebot.schedule.application;

import com.cinebot.catalog.application.CatalogQueryService;
import com.cinebot.catalog.application.MovieDisplayInfo;
import com.cinebot.catalog.application.MovieSchedulingInfo;
import com.cinebot.cinema.application.LayoutRow;
import com.cinebot.cinema.application.LayoutSeat;
import com.cinebot.cinema.application.RoomLayout;
import com.cinebot.cinema.application.RoomLayoutService;
import com.cinebot.common.domain.MovieStatus;
import com.cinebot.common.domain.ShowtimeStatus;
import com.cinebot.common.error.ApiException;
import com.cinebot.common.error.ErrorCode;
import com.cinebot.common.time.CinemaTime;
import com.cinebot.pricing.application.PriceQuote;
import com.cinebot.pricing.application.PricingService;
import com.cinebot.schedule.api.MovieRef;
import com.cinebot.schedule.api.MovieShowtimesResponse;
import com.cinebot.schedule.api.RoomRef;
import com.cinebot.schedule.api.ShowtimeDayResponse;
import com.cinebot.schedule.api.ShowtimeDetailResponse;
import com.cinebot.schedule.api.ShowtimeSlotResponse;
import com.cinebot.schedule.api.TicketPrices;
import com.cinebot.schedule.domain.ShowtimeAvailability;
import com.cinebot.schedule.infra.ScheduleProperties;
import com.cinebot.schedule.infra.ShowtimeEntity;
import com.cinebot.schedule.infra.ShowtimeRepository;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ScheduleView {

    private final CatalogQueryService catalog;
    private final RoomLayoutService rooms;
    private final PricingService pricing;
    private final ShowtimeOccupancy occupancy;
    private final ShowtimeRepository showtimes;
    private final CinemaTime cinemaTime;
    private final ScheduleProperties properties;

    public ScheduleView(
            CatalogQueryService catalog,
            RoomLayoutService rooms,
            PricingService pricing,
            ShowtimeOccupancy occupancy,
            ShowtimeRepository showtimes,
            CinemaTime cinemaTime,
            ScheduleProperties properties) {
        this.catalog = catalog;
        this.rooms = rooms;
        this.pricing = pricing;
        this.occupancy = occupancy;
        this.showtimes = showtimes;
        this.cinemaTime = cinemaTime;
        this.properties = properties;
    }

    @Transactional(readOnly = true)
    public MovieShowtimesResponse list(String slug, LocalDate from, int days) {
        MovieSchedulingInfo movie = catalog.findMovieBySlug(slug)
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND, null));
        LocalDate today = cinemaTime.today();
        LocalDate resolvedFrom = from == null ? today : from;
        int windowDays = Math.max(properties.getWindowDays(), 1);
        LocalDate last = today.plusDays(windowDays - 1L);
        if (resolvedFrom.isBefore(today) || resolvedFrom.isAfter(last)) {
            throw new ApiException(ErrorCode.VALIDATION_FAILED, null);
        }
        if (movie.status() == MovieStatus.COMING_SOON || movie.status() == MovieStatus.ENDED) {
            return new MovieShowtimesResponse(movie.slug(), resolvedFrom, emptyDays(resolvedFrom, days));
        }
        List<ShowtimeEntity> found = listed(movie.id(), resolvedFrom, days);
        Map<Long, Integer> unavailable = found.isEmpty()
                ? Map.of()
                : occupancy.unavailableUnits(found.stream().map(ShowtimeEntity::getId).toList());
        Map<Long, RoomLayout> layouts = new HashMap<>();
        Map<Instant, PriceQuote> quotes = new HashMap<>();
        Map<LocalDate, List<ShowtimeSlotResponse>> slotsByDay = new HashMap<>();
        for (ShowtimeEntity showtime : found) {
            LocalDate date = cinemaTime.atCinema(showtime.getStartsAt()).toLocalDate();
            RoomLayout layout = layouts.computeIfAbsent(showtime.getRoomId(), rooms::getLayout);
            PriceQuote quote = quotes.computeIfAbsent(showtime.getStartsAt(), pricing::quote);
            int total = activeUnits(layout);
            int left = SeatAvailability.seatsLeft(total, unavailable.getOrDefault(showtime.getId(), 0));
            ShowtimeAvailability availability = SeatAvailability.of(salesOpen(showtime, movie), left, total);
            slotsByDay.computeIfAbsent(date, ignored -> new ArrayList<>()).add(new ShowtimeSlotResponse(
                    showtime.getId(),
                    showtime.getStartsAt(),
                    showtime.getEndsAt(),
                    new RoomRef(layout.roomId(), layout.roomName()),
                    quote.dayType(),
                    left,
                    total,
                    availability));
        }
        List<ShowtimeDayResponse> dayResponses = new ArrayList<>(days);
        for (int i = 0; i < days; i++) {
            LocalDate date = resolvedFrom.plusDays(i);
            dayResponses.add(new ShowtimeDayResponse(date, slotsByDay.getOrDefault(date, List.of())));
        }
        return new MovieShowtimesResponse(movie.slug(), resolvedFrom, dayResponses);
    }

    @Transactional(readOnly = true)
    public ShowtimeDetailResponse get(long showtimeId, Locale locale) {
        ShowtimeEntity showtime = showtimes.findById(showtimeId)
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND, null));
        MovieSchedulingInfo scheduling = catalog.findMovie(showtime.getMovieId())
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND, null));
        if (scheduling.status() == MovieStatus.ENDED && showtime.getStartsAt().isAfter(cinemaTime.now())) {
            throw new ApiException(ErrorCode.NOT_FOUND, null);
        }
        MovieDisplayInfo display = catalog.findMovieDisplay(showtime.getMovieId(), localeOrVietnamese(locale))
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND, null));
        RoomLayout layout = rooms.getLayout(showtime.getRoomId());
        PriceQuote quote = pricing.quote(showtime.getStartsAt());
        return new ShowtimeDetailResponse(
                showtime.getId(),
                showtime.getStatus(),
                showtime.getStartsAt(),
                showtime.getEndsAt(),
                salesOpen(showtime, scheduling),
                quote.dayType(),
                new RoomRef(layout.roomId(), layout.roomName()),
                new MovieRef(
                        display.id(),
                        display.slug(),
                        display.title(),
                        display.ageRating(),
                        display.durationMin(),
                        display.posterUrl(),
                        display.backdropUrl()),
                new TicketPrices(quote.adult(), quote.student(), quote.couple()),
                quote.holdMinutes(),
                SeatAvailability.MAX_SEAT_UNITS);
    }

    private List<ShowtimeEntity> listed(long movieId, LocalDate from, int days) {
        ZonedDateTime windowStart = from.atStartOfDay(cinemaTime.zone());
        ZonedDateTime windowEnd = from.plusDays(days).atStartOfDay(cinemaTime.zone());
        Instant now = cinemaTime.now();
        Instant lowerExclusive = windowStart.toInstant().minusNanos(1);
        if (!now.isBefore(windowStart.toInstant())) {
            lowerExclusive = now;
        }
        return showtimes.findListed(movieId, ShowtimeStatus.SCHEDULED, lowerExclusive, windowEnd.toInstant());
    }

    private boolean salesOpen(ShowtimeEntity showtime, MovieSchedulingInfo movie) {
        return showtime.getStatus() == ShowtimeStatus.SCHEDULED
                && movie.status() == MovieStatus.NOW_SHOWING
                && showtime.getStartsAt().isAfter(cinemaTime.now());
    }

    private static List<ShowtimeDayResponse> emptyDays(LocalDate from, int days) {
        List<ShowtimeDayResponse> dayResponses = new ArrayList<>(days);
        for (int i = 0; i < days; i++) {
            dayResponses.add(new ShowtimeDayResponse(from.plusDays(i), List.of()));
        }
        return dayResponses;
    }

    private static int activeUnits(RoomLayout layout) {
        int total = 0;
        for (LayoutRow row : layout.rows()) {
            for (LayoutSeat seat : row.seats()) {
                if (seat.active()) {
                    total++;
                }
            }
        }
        return total;
    }

    private static Locale localeOrVietnamese(Locale locale) {
        if (locale == null || locale.getLanguage() == null || locale.getLanguage().isBlank()) {
            return Locale.forLanguageTag("vi");
        }
        return locale;
    }
}

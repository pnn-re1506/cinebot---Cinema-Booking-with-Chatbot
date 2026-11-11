package com.cinebot.schedule.application;

import com.cinebot.catalog.application.CatalogQueryService;
import com.cinebot.catalog.application.MovieSchedulingInfo;
import com.cinebot.cinema.application.RoomLayout;
import com.cinebot.cinema.application.RoomLayoutService;
import com.cinebot.common.domain.MovieStatus;
import com.cinebot.common.time.CinemaTime;
import com.cinebot.schedule.domain.DaysOfWeekMask;
import com.cinebot.schedule.infra.ScheduleProperties;
import com.cinebot.schedule.infra.ShowtimeTemplateEntity;
import com.cinebot.schedule.infra.ShowtimeTemplateRepository;
import java.sql.SQLException;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Optional;
import java.util.Random;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

/**
 * Fills today through today + 6 days from active templates (BR-25). Overlaps are skipped (BR-22).
 * Only now-showing movies are scheduled (BR-23).
 */
@Service
public class RollingShowtimeGenerator {

    private static final Logger log = LoggerFactory.getLogger(RollingShowtimeGenerator.class);

    private final ShowtimeTemplateRepository templates;
    private final CatalogQueryService catalog;
    private final RoomLayoutService rooms;
    private final ShowtimeInserter inserter;
    private final CinemaTime cinemaTime;
    private final ScheduleProperties properties;

    public RollingShowtimeGenerator(
            ShowtimeTemplateRepository templates,
            CatalogQueryService catalog,
            RoomLayoutService rooms,
            ShowtimeInserter inserter,
            CinemaTime cinemaTime,
            ScheduleProperties properties) {
        this.templates = templates;
        this.catalog = catalog;
        this.rooms = rooms;
        this.inserter = inserter;
        this.cinemaTime = cinemaTime;
        this.properties = properties;
    }

    public int generateWindow() {
        LocalDate today = cinemaTime.today();
        int windowDays = Math.max(properties.getWindowDays(), 1);
        LocalDate last = today.plusDays(windowDays - 1L);
        int created = 0;
        for (ShowtimeTemplateEntity template : templates.findByActiveTrue()) {
            created += generate(template, today, last);
        }
        log.info("Rolling window {} through {} created {} showtimes", today, last, created);
        return created;
    }

    private int generate(ShowtimeTemplateEntity template, LocalDate today, LocalDate last) {
        Optional<MovieSchedulingInfo> movie = catalog.findMovie(template.getMovieId());
        if (movie.isEmpty()) {
            log.warn("Skipping template {} because movie {} is unknown", template.getId(), template.getMovieId());
            return 0;
        }
        if (movie.get().status() != MovieStatus.NOW_SHOWING) {
            return 0;
        }
        RoomLayout layout = layoutOrNull(template);
        if (layout == null) {
            return 0;
        }
        ZoneId zone = cinemaTime.zone();
        int created = 0;
        for (LocalDate date = today; !date.isAfter(last); date = date.plusDays(1)) {
            if (!DaysOfWeekMask.includes(template.getDaysOfWeek(), date.getDayOfWeek())) {
                continue;
            }
            Instant startsAt = date.atTime(template.getStartTime()).atZone(zone).toInstant();
            Instant endsAt = startsAt.plus(Duration.ofMinutes(movie.get().durationMin()));
            Instant blockedUntil = endsAt.plus(Duration.ofMinutes(layout.cleanupMinutes()));
            long seed = showtimeSeed(movie.get().id(), template.getRoomId(), startsAt);
            int percent = occupancyPercent(seed, properties.getOccupancyMinPercent(), properties.getOccupancyMaxPercent());
            if (insert(template, movie.get().id(), startsAt, endsAt, blockedUntil, percent, seed)) {
                created++;
            }
        }
        return created;
    }

    private boolean insert(
            ShowtimeTemplateEntity template,
            long movieId,
            Instant startsAt,
            Instant endsAt,
            Instant blockedUntil,
            int percent,
            long seed) {
        try {
            return inserter.insert(movieId, template.getRoomId(), startsAt, endsAt, blockedUntil, template.getId(), percent, seed);
        } catch (DataIntegrityViolationException ex) {
            String state = sqlState(ex);
            if ("23P01".equals(state) || "23505".equals(state)) {
                log.warn("Skipped showtime roomId={} startsAt={} sqlState={}", template.getRoomId(), startsAt, state);
                return false;
            }
            throw ex;
        }
    }

    private RoomLayout layoutOrNull(ShowtimeTemplateEntity template) {
        try {
            return rooms.getLayout(template.getRoomId());
        } catch (RuntimeException ex) {
            log.warn("Skipping template {} because room {} has no layout", template.getId(), template.getRoomId());
            return null;
        }
    }

    static long showtimeSeed(long movieId, long roomId, Instant startsAt) {
        long seed = startsAt.getEpochSecond();
        seed = 31 * seed + movieId;
        seed = 31 * seed + roomId;
        return seed;
    }

    static int occupancyPercent(long seed, int minInclusive, int maxInclusive) {
        int span = maxInclusive - minInclusive + 1;
        if (span <= 0) {
            return minInclusive;
        }
        return minInclusive + new Random(seed).nextInt(span);
    }

    private static String sqlState(DataIntegrityViolationException ex) {
        Throwable cause = ex.getMostSpecificCause();
        if (cause instanceof SQLException sql) {
            return sql.getSQLState();
        }
        return null;
    }
}

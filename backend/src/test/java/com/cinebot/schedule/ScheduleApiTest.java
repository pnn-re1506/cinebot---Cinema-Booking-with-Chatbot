package com.cinebot.schedule;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.cinebot.cinema.application.LayoutRow;
import com.cinebot.cinema.application.LayoutSeat;
import com.cinebot.common.domain.MovieStatus;
import com.cinebot.common.domain.SeatType;
import com.cinebot.common.domain.ShowtimeStatus;
import com.cinebot.common.time.CinemaTime;
import com.cinebot.schedule.domain.ShowtimeSource;
import com.cinebot.schedule.infra.ShowtimeEntity;
import com.fasterxml.jackson.databind.JsonNode;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

class ScheduleApiTest extends ScheduleIntegrationTest {

    @Test
    void listAndDetailMatchTheContract() throws Exception {
        Film film = film(MovieStatus.NOW_SHOWING, 20, 0);
        LocalDate tomorrow = cinemaTime.today().plusDays(1);
        Instant atHalfPastMidnight = tomorrow.atTime(0, 30).atZone(CinemaTime.ZONE).toInstant();
        long listedId = showtime(film, atHalfPastMidnight);
        LocalDate tuesday = cinemaTime.today().plusDays(2);
        while (tuesday.getDayOfWeek() != DayOfWeek.TUESDAY) {
            tuesday = tuesday.plusDays(1);
        }
        LocalDate monday = tuesday.minusDays(1);
        LocalDate sunday = cinemaTime.today().plusDays(2);
        while (sunday.getDayOfWeek() != DayOfWeek.SUNDAY) {
            sunday = sunday.plusDays(1);
        }
        long discountId = showtime(film(MovieStatus.NOW_SHOWING, 4, 0), tuesday.atTime(0, 30).atZone(CinemaTime.ZONE).toInstant());
        long weekdayId = showtime(film(MovieStatus.NOW_SHOWING, 4, 0), monday.atTime(23, 30).atZone(CinemaTime.ZONE).toInstant());
        long weekendId = showtime(film(MovieStatus.NOW_SHOWING, 4, 0), sunday.atTime(0, 30).atZone(CinemaTime.ZONE).toInstant());

        String body = mockMvc.perform(get("/api/movies/{slug}/showtimes", film.slug()).param("from", tomorrow.toString()).param("days", "1"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andReturn().getResponse().getContentAsString();
        JsonNode list = objectMapper.readTree(body);
        assertThat(names(list)).containsExactlyInAnyOrder("movieSlug", "from", "days");
        assertThat(list.get("movieSlug").asText()).isEqualTo(film.slug());
        assertThat(list.get("from").asText()).isEqualTo(tomorrow.toString());
        assertThat(list.get("days")).hasSize(1);
        JsonNode day = list.get("days").get(0);
        assertThat(names(day)).containsExactlyInAnyOrder("date", "showtimes");
        assertThat(day.get("date").asText()).isEqualTo(tomorrow.toString());
        JsonNode slot = slot(day.get("showtimes"), listedId);
        assertThat(names(slot)).containsExactlyInAnyOrder(
                "id", "startsAt", "endsAt", "room", "dayType", "seatsLeft", "totalSeats", "availability");
        assertThat(slot.get("id").isIntegralNumber()).isTrue();
        assertThat(slot.get("startsAt").asText()).isEqualTo(offset(atHalfPastMidnight));
        assertThat(slot.get("startsAt").asText()).endsWith("+07:00");
        assertThat(slot.get("endsAt").asText()).endsWith("+07:00");
        assertThat(slot.get("seatsLeft").asInt()).isEqualTo(20);
        assertThat(slot.get("totalSeats").asInt()).isEqualTo(20);
        assertThat(slot.get("availability").asText()).isEqualTo("AVAILABLE");
        assertThat(names(slot.get("room"))).containsExactlyInAnyOrder("id", "name");
        assertThat(slot.get("room").get("name").asText()).isEqualTo(film.roomName());

        JsonNode detail = detail(discountId, "en");
        assertThat(names(detail)).containsExactlyInAnyOrder(
                "id", "status", "startsAt", "endsAt", "salesOpen", "dayType", "room", "movie", "prices", "holdMinutes", "maxSeatUnits");
        assertThat(detail.get("status").asText()).isEqualTo("SCHEDULED");
        assertThat(detail.get("salesOpen").isBoolean()).isTrue();
        assertThat(detail.get("salesOpen").asBoolean()).isTrue();
        assertThat(detail.get("dayType").asText()).isEqualTo("DISCOUNT_DAY");
        assertThat(detail.get("startsAt").asText()).isEqualTo(offset(tuesday.atTime(0, 30).atZone(CinemaTime.ZONE).toInstant()));
        assertThat(detail.get("holdMinutes").asInt()).isEqualTo(10);
        assertThat(detail.get("maxSeatUnits").isIntegralNumber()).isTrue();
        assertThat(detail.get("maxSeatUnits").asInt()).isEqualTo(8);
        assertThat(names(detail.get("prices"))).containsExactlyInAnyOrder("adult", "student", "couple");
        assertThat(detail.get("prices").get("adult").asLong()).isEqualTo(45_000L);
        assertThat(detail.get("prices").get("student").asLong()).isEqualTo(45_000L);
        assertThat(detail.get("prices").get("couple").asLong()).isEqualTo(100_000L);
        assertThat(names(detail.get("movie"))).containsExactlyInAnyOrder(
                "id", "slug", "title", "ageRating", "durationMin", "posterUrl", "backdropUrl");
        assertThat(detail.get("movie").get("title").asText()).isEqualTo("Title");
        assertThat(detail.get("movie").get("ageRating").asText()).isEqualTo("T13");
        assertThat(detail(weekdayId, "vi").get("dayType").asText()).isEqualTo("WEEKDAY");
        assertThat(detail(weekdayId, "vi").get("movie").get("title").asText()).isEqualTo("Tieu de");
        assertThat(detail(weekdayId, "vi").get("prices").get("adult").asLong()).isEqualTo(55_000L);
        assertThat(detail(weekendId, null).get("dayType").asText()).isEqualTo("WEEKEND");
        assertThat(detail(weekendId, null).get("prices").get("adult").asLong()).isEqualTo(65_000L);
        assertThat(detail(weekendId, null).get("prices").get("couple").asLong()).isEqualTo(140_000L);
        assertThat(detail(weekendId, null).get("movie").get("title").asText()).isEqualTo("Tieu de");
    }

    @Test
    void availabilityUsesSoldAndHeldUnits() throws Exception {
        Film open = film(MovieStatus.NOW_SHOWING, 20, 0);
        long availableId = showtime(open, cinemaTime.now().plus(Duration.ofHours(5)));
        holds.hold(availableId, 18);
        long almostId = showtime(open, cinemaTime.now().plus(Duration.ofHours(9)));
        holds.hold(almostId, 19);
        long soldOutId = showtime(open, cinemaTime.now().plus(Duration.ofHours(13)));
        holds.hold(soldOutId, 20);

        Film couple = film(MovieStatus.NOW_SHOWING, 0, 0);
        List<LayoutSeat> singles = new ArrayList<>();
        for (int number = 1; number <= 4; number++) {
            singles.add(insertSeat(couple.roomId(), "A", number, SeatType.SINGLE, true));
        }
        LayoutSeat coupleSeat = insertSeat(couple.roomId(), "K", 1, SeatType.COUPLE, true);
        registerRoom(couple.roomId(), couple.roomName(), 15, List.of(
                new LayoutRow("A", SeatType.SINGLE, singles),
                new LayoutRow("K", SeatType.COUPLE, List.of(coupleSeat))));
        long coupleShow = showtime(couple, cinemaTime.now().plus(Duration.ofHours(6)));
        UUID bookingId = jdbc.queryForObject(
                """
                INSERT INTO bookings (
                    code, showtime_id, channel, access_token_hash, status, locale,
                    ticket_subtotal, snack_subtotal, snack_discount, total, points_earned)
                VALUES (?, ?, 'ADMIN', 'hash', 'CONFIRMED', 'vi', 100000, 0, 0, 100000, 0) RETURNING id
                """,
                UUID.class,
                UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase(),
                coupleShow);
        jdbc.update(
                "INSERT INTO sold_seats (showtime_id, seat_id, booking_id, sold_at) VALUES (?, ?, ?, now())",
                coupleShow,
                coupleSeat.id(),
                bookingId);

        String body = mockMvc.perform(get("/api/movies/{slug}/showtimes", open.slug()))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        JsonNode days = objectMapper.readTree(body).get("days");
        assertThat(findSlot(days, availableId).get("availability").asText()).isEqualTo("AVAILABLE");
        assertThat(findSlot(days, availableId).get("seatsLeft").asInt()).isEqualTo(2);
        assertThat(findSlot(days, almostId).get("availability").asText()).isEqualTo("ALMOST_FULL");
        assertThat(findSlot(days, almostId).get("seatsLeft").asInt()).isEqualTo(1);
        assertThat(findSlot(days, soldOutId).get("availability").asText()).isEqualTo("SOLD_OUT");
        assertThat(findSlot(days, soldOutId).get("seatsLeft").asInt()).isZero();

        String coupleBody = mockMvc.perform(get("/api/movies/{slug}/showtimes", couple.slug()))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        JsonNode coupleSlot = findSlot(objectMapper.readTree(coupleBody).get("days"), coupleShow);
        assertThat(coupleSlot.get("totalSeats").asInt()).isEqualTo(5);
        assertThat(coupleSlot.get("seatsLeft").asInt()).isEqualTo(4);
    }

    @Test
    void pastShowtimesAreHiddenAndClosed() throws Exception {
        Film film = film(MovieStatus.NOW_SHOWING, 6, 0);
        long pastId = showtime(film, cinemaTime.now().minus(Duration.ofHours(3)));
        long futureId = showtime(film, cinemaTime.now().plus(Duration.ofHours(4)));
        String body = mockMvc.perform(get("/api/movies/{slug}/showtimes", film.slug()))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        JsonNode days = objectMapper.readTree(body).get("days");
        assertThat(contains(days, futureId)).isTrue();
        assertThat(contains(days, pastId)).isFalse();
        JsonNode past = detail(pastId, "vi");
        assertThat(past.get("salesOpen").asBoolean()).isFalse();
        assertThat(past.has("availability")).isFalse();
    }

    @Test
    void comingSoonDaysAreEmptyAndDetailStaysClosed() throws Exception {
        Film soon = film(MovieStatus.COMING_SOON, 4, 0);
        long soonId = showtime(soon, cinemaTime.now().plus(Duration.ofDays(1)));
        LocalDate today = cinemaTime.today();
        String soonBody = mockMvc.perform(get("/api/movies/{slug}/showtimes", soon.slug()))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        JsonNode soonJson = objectMapper.readTree(soonBody);
        assertThat(soonJson.get("days")).hasSize(7);
        assertThat(soonJson.get("from").asText()).isEqualTo(today.toString());
        for (JsonNode day : soonJson.get("days")) {
            assertThat(day.get("showtimes")).isEmpty();
        }
        assertThat(detail(soonId, "vi").get("salesOpen").asBoolean()).isFalse();
    }

    @Test
    void endedMovieDaysAreEmptyLikeComingSoon() throws Exception {
        Film ended = film(MovieStatus.ENDED, 4, 0);
        Instant now = cinemaTime.now();
        LocalDate today = cinemaTime.today();
        long futureId = showtime(ended, now.plus(Duration.ofHours(5)));
        long startedId = showtime(ended, now.minus(Duration.ofHours(1)));

        String body = mockMvc.perform(get("/api/movies/{slug}/showtimes", ended.slug()))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        JsonNode json = objectMapper.readTree(body);
        assertThat(names(json)).containsExactlyInAnyOrder("movieSlug", "from", "days");
        assertThat(json.get("movieSlug").asText()).isEqualTo(ended.slug());
        assertThat(json.get("from").asText()).isEqualTo(today.toString());
        assertThat(json.get("days")).hasSize(7);
        for (int i = 0; i < json.get("days").size(); i++) {
            JsonNode day = json.get("days").get(i);
            assertThat(names(day)).containsExactlyInAnyOrder("date", "showtimes");
            assertThat(day.get("date").asText()).isEqualTo(today.plusDays(i).toString());
            assertThat(day.get("showtimes")).isEmpty();
        }
        assertThat(contains(json.get("days"), futureId)).isFalse();
        assertThat(contains(json.get("days"), startedId)).isFalse();

        LocalDate from = today.plusDays(1);
        String rangedBody = mockMvc.perform(get("/api/movies/{slug}/showtimes", ended.slug())
                        .param("from", from.toString())
                        .param("days", "2"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        JsonNode ranged = objectMapper.readTree(rangedBody);
        assertThat(ranged.get("from").asText()).isEqualTo(from.toString());
        assertThat(ranged.get("days")).hasSize(2);
        assertThat(ranged.get("days").get(0).get("date").asText()).isEqualTo(from.toString());
        assertThat(ranged.get("days").get(1).get("date").asText()).isEqualTo(from.plusDays(1).toString());
        assertThat(ranged.get("days").get(0).get("showtimes")).isEmpty();
        assertThat(ranged.get("days").get(1).get("showtimes")).isEmpty();

        mockMvc.perform(get("/api/movies/{slug}/showtimes", ended.slug()).param("from", today.minusDays(1).toString()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
        mockMvc.perform(get("/api/movies/{slug}/showtimes", ended.slug()).param("from", today.plusDays(7).toString()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
        mockMvc.perform(get("/api/movies/{slug}/showtimes", ended.slug()).param("days", "8"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
        mockMvc.perform(get("/api/movies/{slug}/showtimes", ended.slug()).param("days", "0"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
    }

    @Test
    void endedFutureShowtimeIsNotFoundAndStartedShowtimeStaysClosed() throws Exception {
        Film ended = film(MovieStatus.ENDED, 4, 0);
        Instant now = cinemaTime.now();
        long futureId = showtime(ended, now.plus(Duration.ofHours(5)));
        long startedId = showtime(ended, now.minus(Duration.ofHours(1)));

        mockMvc.perform(get("/api/showtimes/{showtimeId}", futureId).header("Accept-Language", "vi"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));

        JsonNode started = detail(startedId, "vi");
        assertThat(started.get("id").asLong()).isEqualTo(startedId);
        assertThat(started.get("status").asText()).isEqualTo("SCHEDULED");
        assertThat(started.get("salesOpen").asBoolean()).isFalse();
    }

    @Test
    void unknownSlugOrIdIsNotFoundAndBadQueryIsValidationFailed() throws Exception {
        Film film = film(MovieStatus.NOW_SHOWING, 4, 0);
        mockMvc.perform(get("/api/movies/{slug}/showtimes", "missing-movie"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));
        mockMvc.perform(get("/api/showtimes/{showtimeId}", 0))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));
        mockMvc.perform(get("/api/movies/{slug}/showtimes", film.slug()).param("from", cinemaTime.today().minusDays(1).toString()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
        mockMvc.perform(get("/api/movies/{slug}/showtimes", film.slug()).param("from", cinemaTime.today().plusDays(7).toString()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
        mockMvc.perform(get("/api/movies/{slug}/showtimes", film.slug()).param("days", "8"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
        mockMvc.perform(get("/api/movies/{slug}/showtimes", film.slug()).param("days", "0"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
        mockMvc.perform(get("/api/movies/{slug}/showtimes", "Not-A-Slug"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
    }

    private JsonNode detail(long id, String language) throws Exception {
        var request = get("/api/showtimes/{showtimeId}", id);
        if (language != null) {
            request.header("Accept-Language", language);
        }
        String body = mockMvc.perform(request)
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(body);
    }

    private Film film(MovieStatus status, int singles, int ignored) {
        String slug = uniqueSlug("api");
        long movieId = insertMovie(slug, 110, status);
        registerMovie(movieId, slug, 110, status, "Tieu de", "Title");
        long roomId = insertRoom(slug, 15);
        String roomName = "Room " + roomId;
        if (singles > 0) {
            registerRoom(roomId, roomName, 15, List.of(new LayoutRow("A", SeatType.SINGLE, insertSingleRow(roomId, "A", singles))));
        }
        return new Film(movieId, slug, roomId, roomName);
    }

    private long showtime(Film film, Instant starts) {
        return showtimes.save(new ShowtimeEntity(
                film.movieId(),
                film.roomId(),
                starts,
                starts.plus(Duration.ofMinutes(110)),
                starts.plus(Duration.ofMinutes(125)),
                ShowtimeStatus.SCHEDULED,
                ShowtimeSource.MANUAL,
                null)).getId();
    }

    private static JsonNode slot(JsonNode showtimes, long id) {
        for (JsonNode slot : showtimes) {
            if (slot.get("id").asLong() == id) {
                return slot;
            }
        }
        throw new AssertionError("missing " + id);
    }

    private static JsonNode findSlot(JsonNode days, long id) {
        for (JsonNode day : days) {
            for (JsonNode slot : day.get("showtimes")) {
                if (slot.get("id").asLong() == id) {
                    return slot;
                }
            }
        }
        throw new AssertionError("missing " + id);
    }

    private static boolean contains(JsonNode days, long id) {
        for (JsonNode day : days) {
            for (JsonNode slot : day.get("showtimes")) {
                if (slot.get("id").asLong() == id) {
                    return true;
                }
            }
        }
        return false;
    }

    private static Set<String> names(JsonNode node) {
        Set<String> fields = new LinkedHashSet<>();
        node.fieldNames().forEachRemaining(fields::add);
        return fields;
    }

    private static String offset(Instant instant) {
        return DateTimeFormatter.ISO_OFFSET_DATE_TIME.format(instant.atZone(CinemaTime.ZONE));
    }

    private record Film(long movieId, String slug, long roomId, String roomName) {
    }
}

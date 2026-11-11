package com.cinebot.schedule;

import static org.assertj.core.api.Assertions.assertThat;

import com.cinebot.cinema.application.LayoutRow;
import com.cinebot.common.domain.MovieStatus;
import com.cinebot.common.domain.SeatType;
import com.cinebot.common.time.CinemaTime;
import com.cinebot.schedule.application.RollingShowtimeGenerator;
import java.sql.Timestamp;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZonedDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;

class RollingShowtimeGeneratorTest extends ScheduleIntegrationTest {

    @Test
    void skipsOverlapsKeepsAdjacentAndIsIdempotent() {
        String slug = uniqueSlug("overlap");
        long movieId = insertMovie(slug, 120, MovieStatus.NOW_SHOWING);
        registerMovie(movieId, slug, 120, MovieStatus.NOW_SHOWING, "VI", "EN");
        long roomId = insertRoom(slug, 15);
        registerRoom(roomId, slug, 15, List.of(
                new LayoutRow("A", SeatType.SINGLE, insertSingleRow(roomId, "A", 10)),
                new LayoutRow("B", SeatType.SINGLE, insertSingleRow(roomId, "B", 10)),
                new LayoutRow("C", SeatType.SINGLE, insertSingleRow(roomId, "C", 10)),
                new LayoutRow("D", SeatType.SINGLE, insertSingleRow(roomId, "D", 10))));
        saveTemplate(movieId, roomId, LocalTime.of(10, 0), "MON", "TUE", "WED", "THU", "FRI", "SAT", "SUN");
        saveTemplate(movieId, roomId, LocalTime.of(12, 0), "MON", "TUE", "WED", "THU", "FRI", "SAT", "SUN");
        saveTemplate(movieId, roomId, LocalTime.of(12, 15), "MON", "TUE", "WED", "THU", "FRI", "SAT", "SUN");
        saveTemplate(movieId, roomId, LocalTime.of(14, 30), "MON", "TUE", "WED", "THU", "FRI", "SAT", "SUN");
        Instant cancelledStart = ZonedDateTime.of(2026, 11, 16, 15, 0, 0, 0, CinemaTime.ZONE).toInstant();
        jdbc.update(
                """
                INSERT INTO showtimes (movie_id, room_id, starts_at, ends_at, blocked_until, status, source)
                VALUES (?, ?, ?, ?, ?, 'CANCELLED', 'MANUAL')
                """,
                movieId,
                roomId,
                Timestamp.from(cancelledStart),
                Timestamp.from(cancelledStart.plus(Duration.ofHours(2))),
                Timestamp.from(cancelledStart.plus(Duration.ofHours(3))));
        try {
            RollingShowtimeGenerator generator = generatorAt(ZonedDateTime.of(2026, 11, 16, 8, 0, 0, 0, CinemaTime.ZONE));
            int created = generator.generateWindow();
            assertThat(created).isEqualTo(21);
            assertThat(countAt(roomId, LocalTime.of(10, 0))).isEqualTo(7);
            assertThat(countAt(roomId, LocalTime.of(12, 0))).isZero();
            assertThat(countAt(roomId, LocalTime.of(12, 15))).isEqualTo(7);
            assertThat(countAt(roomId, LocalTime.of(14, 30))).isEqualTo(7);
            var sample = jdbc.queryForMap(
                    """
                    SELECT starts_at, ends_at, blocked_until, source, template_id
                    FROM showtimes WHERE room_id = ? AND status = 'SCHEDULED'
                    ORDER BY starts_at LIMIT 1
                    """,
                    roomId);
            Instant starts = toInstant(sample.get("starts_at"));
            assertThat(toInstant(sample.get("ends_at"))).isEqualTo(starts.plus(Duration.ofMinutes(120)));
            assertThat(toInstant(sample.get("blocked_until"))).isEqualTo(starts.plus(Duration.ofMinutes(135)));
            assertThat(sample.get("source")).isEqualTo("TEMPLATE");
            assertThat(sample.get("template_id")).isNotNull();
            int bookings = bookings(roomId);
            assertThat(bookings).isEqualTo(21);
            assertThat(generator.generateWindow()).isZero();
            assertThat(scheduled(roomId)).isEqualTo(21);
            assertThat(bookings(roomId)).isEqualTo(bookings);
            Integer minSold = jdbc.queryForObject(
                    """
                    SELECT min(cnt) FROM (
                        SELECT count(*) AS cnt FROM sold_seats ss
                        JOIN showtimes s ON s.id = ss.showtime_id
                        WHERE s.room_id = ? AND s.status = 'SCHEDULED' GROUP BY s.id
                    ) counts
                    """,
                    Integer.class,
                    roomId);
            Integer maxSold = jdbc.queryForObject(
                    """
                    SELECT max(cnt) FROM (
                        SELECT count(*) AS cnt FROM sold_seats ss
                        JOIN showtimes s ON s.id = ss.showtime_id
                        WHERE s.room_id = ? AND s.status = 'SCHEDULED' GROUP BY s.id
                    ) counts
                    """,
                    Integer.class,
                    roomId);
            assertThat(minSold).isBetween(6, 14);
            assertThat(maxSold).isBetween(6, 14);
        } finally {
            jdbc.update("UPDATE showtime_templates SET active = false WHERE room_id = ?", roomId);
        }
    }

    @Test
    void windowFollowsCinemaLocalMidnight() {
        String slug = uniqueSlug("window");
        long movieId = insertMovie(slug, 90, MovieStatus.NOW_SHOWING);
        registerMovie(movieId, slug, 90, MovieStatus.NOW_SHOWING, "VI", "EN");
        long sundayRoom = insertRoom(slug + "-sun", 15);
        long mondayRoom = insertRoom(slug + "-mon", 15);
        registerRoom(sundayRoom, "Sun", 15, List.of(new LayoutRow("A", SeatType.SINGLE, insertSingleRow(sundayRoom, "A", 8))));
        registerRoom(mondayRoom, "Mon", 15, List.of(new LayoutRow("A", SeatType.SINGLE, insertSingleRow(mondayRoom, "A", 8))));
        var sundayTemplate = saveTemplate(movieId, sundayRoom, LocalTime.of(0, 30), "SUN");
        try {
            generatorAt(ZonedDateTime.of(2026, 11, 15, 23, 59, 0, 0, CinemaTime.ZONE)).generateWindow();
            assertThat(scheduled(sundayRoom)).isEqualTo(1);
            assertThat(starts(sundayRoom).get(0)).isEqualTo(Instant.parse("2026-11-14T17:30:00Z"));
            sundayTemplate.setActive(false);
            templates.save(sundayTemplate);
            saveTemplate(movieId, mondayRoom, LocalTime.of(0, 30), "SUN");
            generatorAt(ZonedDateTime.of(2026, 11, 16, 0, 0, 0, 0, CinemaTime.ZONE)).generateWindow();
            assertThat(scheduled(sundayRoom)).isEqualTo(1);
            assertThat(starts(mondayRoom)).containsExactly(Instant.parse("2026-11-21T17:30:00Z"));
        } finally {
            jdbc.update("UPDATE showtime_templates SET active = false WHERE room_id IN (?, ?)", sundayRoom, mondayRoom);
        }
    }

    @Test
    void comingSoonAndInactiveTemplatesAreNotScheduled() {
        String slug = uniqueSlug("soon");
        long soonId = insertMovie(slug, 100, MovieStatus.COMING_SOON);
        registerMovie(soonId, slug, 100, MovieStatus.COMING_SOON, "VI", "EN");
        long roomId = insertRoom(slug, 15);
        registerRoom(roomId, slug, 15, List.of(new LayoutRow("A", SeatType.SINGLE, insertSingleRow(roomId, "A", 4))));
        saveTemplate(soonId, roomId, LocalTime.of(18, 0), "MON", "TUE", "WED", "THU", "FRI", "SAT", "SUN");
        String endedSlug = uniqueSlug("inactive");
        long showingId = insertMovie(endedSlug, 100, MovieStatus.NOW_SHOWING);
        registerMovie(showingId, endedSlug, 100, MovieStatus.NOW_SHOWING, "VI", "EN");
        long inactiveRoom = insertRoom(endedSlug, 15);
        registerRoom(inactiveRoom, endedSlug, 15, List.of(new LayoutRow("A", SeatType.SINGLE, insertSingleRow(inactiveRoom, "A", 4))));
        var inactive = saveTemplate(showingId, inactiveRoom, LocalTime.of(18, 0), "MON");
        inactive.setActive(false);
        templates.save(inactive);
        try {
            generatorAt(ZonedDateTime.of(2026, 11, 16, 9, 0, 0, 0, CinemaTime.ZONE)).generateWindow();
            assertThat(scheduled(roomId)).isZero();
            assertThat(scheduled(inactiveRoom)).isZero();
        } finally {
            jdbc.update("UPDATE showtime_templates SET active = false WHERE room_id IN (?, ?)", roomId, inactiveRoom);
        }
    }

    private RollingShowtimeGenerator generatorAt(ZonedDateTime moment) {
        return new RollingShowtimeGenerator(
                templates,
                catalog,
                rooms,
                inserter,
                new CinemaTime(Clock.fixed(moment.toInstant(), CinemaTime.ZONE), CinemaTime.ZONE),
                properties);
    }

    private int countAt(long roomId, LocalTime time) {
        return jdbc.queryForObject(
                """
                SELECT count(*) FROM showtimes
                WHERE room_id = ? AND status = 'SCHEDULED'
                  AND (starts_at AT TIME ZONE 'Asia/Ho_Chi_Minh')::time = ?
                """,
                Integer.class,
                roomId,
                java.sql.Time.valueOf(time));
    }

    private int scheduled(long roomId) {
        return jdbc.queryForObject(
                "SELECT count(*) FROM showtimes WHERE room_id = ? AND status = 'SCHEDULED'", Integer.class, roomId);
    }

    private int bookings(long roomId) {
        return jdbc.queryForObject(
                """
                SELECT count(*) FROM bookings b
                JOIN showtimes s ON s.id = b.showtime_id
                WHERE s.room_id = ? AND b.channel = 'ADMIN' AND b.status = 'CONFIRMED' AND b.user_id IS NULL
                """,
                Integer.class,
                roomId);
    }

    private List<Instant> starts(long roomId) {
        return jdbc.query(
                "SELECT starts_at FROM showtimes WHERE room_id = ? AND status = 'SCHEDULED' ORDER BY starts_at",
                (rs, row) -> rs.getTimestamp(1).toInstant(),
                roomId);
    }

    private static Instant toInstant(Object value) {
        if (value instanceof Instant instant) {
            return instant;
        }
        if (value instanceof java.time.OffsetDateTime offset) {
            return offset.toInstant();
        }
        if (value instanceof Timestamp timestamp) {
            return timestamp.toInstant();
        }
        throw new IllegalStateException(String.valueOf(value));
    }
}

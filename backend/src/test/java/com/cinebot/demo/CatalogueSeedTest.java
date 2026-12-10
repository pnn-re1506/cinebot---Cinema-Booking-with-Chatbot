package com.cinebot.demo;

import static org.assertj.core.api.Assertions.assertThat;

import com.cinebot.cinema.application.LayoutRow;
import com.cinebot.cinema.application.LayoutSeat;
import com.cinebot.cinema.application.RoomLayout;
import com.cinebot.cinema.application.RoomLayoutService;
import com.cinebot.common.domain.SeatType;
import com.cinebot.common.time.CinemaTime;
import com.cinebot.demo.seed.CatalogueSeedLoader;
import com.cinebot.demo.seed.CatalogueSeedRunner;
import com.cinebot.schedule.infra.TemplateSeedLoader;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;

class CatalogueSeedTest extends com.cinebot.IntegrationTestBase {

    private static final List<String> COMING_SOON = List.of(
            "my-neighbor-totoro", "cast-away", "the-green-mile", "training-day", "saving-private-ryan");

    @Autowired
    private CatalogueSeedLoader loader;

    @Autowired
    private RoomLayoutService layouts;

    @Autowired
    private CinemaTime cinemaTime;

    @Autowired
    private JdbcTemplate jdbc;

    @BeforeEach
    void prepare() {
        SeedIsolation.releaseCanonicalRoomNames(jdbc);
        for (String slug : COMING_SOON) {
            deleteMovie(slug);
        }
    }

    @Test
    void seedIsIdempotentAndComingSoonUsesTheClock() {
        loader.load();
        assertCounts();
        assertLayouts();
        assertThat(openingHours()).isEqualTo("08:30 \u2013 24:00");
        LocalDate today = cinemaTime.today();
        assertThat(releaseDate("my-neighbor-totoro")).isEqualTo(today.plusDays(7));
        assertThat(releaseDate("cast-away")).isEqualTo(today.plusDays(14));
        assertThat(releaseDate("the-green-mile")).isEqualTo(today.plusDays(21));
        assertThat(releaseDate("training-day")).isEqualTo(today.plusDays(28));
        assertThat(releaseDate("saving-private-ryan")).isEqualTo(today.plusDays(35));
        assertThat(offset("my-neighbor-totoro")).isEqualTo(7);
        assertThat(offset("toy-story")).isNull();
        assertThat(releaseDate("toy-story")).isEqualTo(LocalDate.of(1995, 11, 22));

        jdbc.update("UPDATE movies SET release_date = '2000-01-01' WHERE slug = 'my-neighbor-totoro'");
        loader.load();
        assertThat(releaseDate("my-neighbor-totoro")).isEqualTo(LocalDate.of(2000, 1, 1));
        jdbc.update("UPDATE movies SET release_date = ? WHERE slug = 'my-neighbor-totoro'", today.plusDays(7));

        loader.load();
        assertCounts();
        assertThat(CatalogueSeedRunner.class.getAnnotation(Order.class).value())
                .isLessThan(TemplateSeedLoader.class.getAnnotation(Order.class).value());
        assertThat(CatalogueSeedRunner.class.getAnnotation(Profile.class).value()).containsExactly("local", "demo");
    }

    private void assertCounts() {
        assertThat(count("SELECT count(*) FROM cinemas WHERE is_seed = true")).isEqualTo(1);
        assertThat(count("SELECT count(*) FROM rooms WHERE is_seed = true AND name IN ('Room 1','Room 2','Room 3','Room 4','Room 5')"))
                .isEqualTo(5);
        assertThat(count(
                """
                SELECT count(*) FROM seats s
                JOIN rooms r ON r.id = s.room_id
                WHERE r.is_seed = true AND r.name IN ('Room 1','Room 2','Room 3','Room 4','Room 5')
                """)).isEqualTo(570);
        assertThat(count("SELECT count(*) FROM movies WHERE is_seed = true")).isEqualTo(15);
        assertThat(count("SELECT count(*) FROM genres WHERE is_seed = true")).isEqualTo(14);
        assertThat(count("SELECT count(*) FROM snacks WHERE is_seed = true")).isEqualTo(6);
        assertThat(count(
                """
                SELECT count(*) FROM movie_translations t
                JOIN movies m ON m.id = t.movie_id WHERE m.is_seed = true
                """)).isEqualTo(30);
        assertThat(count(
                """
                SELECT count(*) FROM genre_translations t
                JOIN genres g ON g.id = t.genre_id WHERE g.is_seed = true
                """)).isEqualTo(28);
        assertThat(count(
                """
                SELECT count(*) FROM snack_translations t
                JOIN snacks s ON s.id = t.snack_id WHERE s.is_seed = true
                """)).isEqualTo(12);
        assertThat(count(
                """
                SELECT count(*) FROM movie_credits c
                JOIN movies m ON m.id = c.movie_id WHERE m.is_seed = true
                """)).isEqualTo(62);
        assertThat(count(
                """
                SELECT count(*) FROM movie_genres g
                JOIN movies m ON m.id = g.movie_id WHERE m.is_seed = true
                """)).isEqualTo(39);
    }

    private void assertLayouts() {
        assertRoom("Room 1", 176, 160, 8, 16, "A1", "K2", 2);
        assertRoom("Room 2", 140, 126, 7, 14, "A1", "J2", 2);
        assertRoom("Room 3", 108, 96, 6, 12, "A1", "I2", 2);
        assertRoom("Room 4", 108, 96, 6, 12, "A1", "I2", 2);
        assertRoom("Room 5", 70, 60, 5, 10, "A1", "G2", 2);
    }

    private void assertRoom(
            String name, int people, int singles, int couples, int columns, String firstLabel, String coupleLabel, int coupleCol) {
        long roomId = jdbc.queryForObject(
                "SELECT id FROM rooms WHERE name = ? AND is_seed = true", Long.class, name);
        RoomLayout layout = layouts.getLayout(roomId);
        assertThat(layout.roomName()).isEqualTo(name);
        assertThat(layout.cleanupMinutes()).isEqualTo(15);
        assertThat(layout.columns()).isEqualTo(columns);
        assertThat(people(layout)).isEqualTo(people);
        int singleSeats = 0;
        int coupleSeats = 0;
        for (LayoutRow row : layout.rows()) {
            for (LayoutSeat seat : row.seats()) {
                if (seat.seatType() == SeatType.COUPLE) {
                    coupleSeats++;
                } else {
                    singleSeats++;
                }
            }
        }
        assertThat(singleSeats).isEqualTo(singles);
        assertThat(coupleSeats).isEqualTo(couples);
        LayoutSeat first = layout.rows().get(0).seats().get(0);
        assertThat(first.label()).isEqualTo(firstLabel);
        assertThat(first.col()).isZero();
        LayoutRow back = layout.rows().get(layout.rows().size() - 1);
        assertThat(back.seatType()).isEqualTo(SeatType.COUPLE);
        assertThat(back.seats().get(1).label()).isEqualTo(coupleLabel);
        assertThat(back.seats().get(1).col()).isEqualTo(coupleCol);
    }

    private static int people(RoomLayout layout) {
        int people = 0;
        for (LayoutRow row : layout.rows()) {
            int span = row.seatType() == SeatType.COUPLE ? 2 : 1;
            people += row.seats().size() * span;
        }
        return people;
    }

    private String openingHours() {
        return jdbc.queryForObject(
                "SELECT opening_hours FROM cinemas WHERE name = 'CineBot Lumière'", String.class);
    }

    private LocalDate releaseDate(String slug) {
        return jdbc.queryForObject("SELECT release_date FROM movies WHERE slug = ?", LocalDate.class, slug);
    }

    private Integer offset(String slug) {
        return jdbc.queryForObject("SELECT release_offset_days FROM movies WHERE slug = ?", Integer.class, slug);
    }

    private int count(String sql) {
        return jdbc.queryForObject(sql, Integer.class);
    }

    private void deleteMovie(String slug) {
        List<Long> ids = jdbc.query("SELECT id FROM movies WHERE slug = ?", (rs, row) -> rs.getLong(1), slug);
        if (ids.isEmpty()) {
            return;
        }
        long id = ids.get(0);
        Integer bookings = jdbc.queryForObject(
                """
                SELECT count(*) FROM bookings b
                JOIN showtimes s ON s.id = b.showtime_id
                WHERE s.movie_id = ?
                """,
                Integer.class,
                id);
        if (bookings != null && bookings > 0) {
            throw new IllegalStateException("bookings " + slug);
        }
        jdbc.update("DELETE FROM showtimes WHERE movie_id = ?", id);
        jdbc.update("DELETE FROM showtime_templates WHERE movie_id = ?", id);
        jdbc.update("DELETE FROM movie_credits WHERE movie_id = ?", id);
        jdbc.update("DELETE FROM movie_genres WHERE movie_id = ?", id);
        jdbc.update("DELETE FROM movie_translations WHERE movie_id = ?", id);
        jdbc.update("DELETE FROM movies WHERE id = ?", id);
    }
}

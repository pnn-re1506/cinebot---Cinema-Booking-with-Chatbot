package com.cinebot.schedule;

import static org.assertj.core.api.Assertions.assertThat;

import com.cinebot.common.domain.MovieStatus;
import com.cinebot.schedule.infra.RoomNameLookup;
import com.cinebot.schedule.infra.TemplateSeedLoader;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.DefaultResourceLoader;

class TemplateSeedLoaderTest extends ScheduleIntegrationTest {

    @Autowired
    private RoomNameLookup roomNames;

    @Test
    void loadsSeedTemplatesIdempotentlyAndSkipsUnknowns() {
        long movieId = movie("b3-seed-movie");
        long roomId = room("B3 Seed Room");
        registerMovie(movieId, "b3-seed-movie", 120, MovieStatus.NOW_SHOWING, "VI", "EN");
        jdbc.update("DELETE FROM showtime_templates WHERE movie_id = ?", movieId);

        TemplateSeedLoader loader = loader();
        loader.load(new ClassPathResource("seed/templates.json"));

        assertThat(templateCount(movieId)).isEqualTo(1);
        var saved = templates.findByMovieIdAndRoomIdAndStartTime(movieId, roomId, java.time.LocalTime.of(19, 30)).orElseThrow();
        assertThat(saved.getDaysOfWeek()).isEqualTo((short) 127);
        assertThat(saved.isSeed()).isTrue();
        assertThat(saved.isActive()).isTrue();
        assertThat(jdbc.queryForObject("SELECT start_time::text FROM showtime_templates WHERE id = ?", String.class, saved.getId()))
                .startsWith("19:30");
        assertThat(roomId).isPositive();

        jdbc.update("UPDATE showtime_templates SET days_of_week = 1, active = false WHERE movie_id = ?", movieId);
        loader.load(new ClassPathResource("seed/templates.json"));
        assertThat(templateCount(movieId)).isEqualTo(1);
        assertThat(jdbc.queryForObject(
                "SELECT days_of_week FROM showtime_templates WHERE movie_id = ?", Integer.class, movieId)).isEqualTo(127);
        assertThat(jdbc.queryForObject(
                "SELECT active FROM showtime_templates WHERE movie_id = ?", Boolean.class, movieId)).isTrue();
    }

    @Test
    void missingFileLeavesTemplatesUntouched() {
        Integer before = jdbc.queryForObject("SELECT count(*) FROM showtime_templates", Integer.class);
        loader().load(new ClassPathResource("seed/does-not-exist.json"));
        Integer after = jdbc.queryForObject("SELECT count(*) FROM showtime_templates", Integer.class);
        assertThat(after).isEqualTo(before);
    }

    @Test
    void manualTemplateIsNotOverwritten() {
        long movieId = movie("b3-manual-movie");
        long roomId = room("B3 Manual Room");
        registerMovie(movieId, "b3-manual-movie", 120, MovieStatus.NOW_SHOWING, "VI", "EN");
        List<Long> existing = jdbc.query(
                "SELECT id FROM showtime_templates WHERE movie_id = ? AND room_id = ? AND start_time = '18:00'",
                (rs, row) -> rs.getLong(1),
                movieId,
                roomId);
        if (existing.isEmpty()) {
            jdbc.update(
                    """
                    INSERT INTO showtime_templates (movie_id, room_id, start_time, days_of_week, active, is_seed)
                    VALUES (?, ?, '18:00', 1, true, false)
                    """,
                    movieId,
                    roomId);
        } else {
            jdbc.update(
                    "UPDATE showtime_templates SET days_of_week = 1, active = true, is_seed = false WHERE id = ?",
                    existing.get(0));
        }
        loader().load(new ClassPathResource("seed/templates-manual.json"));
        var row = jdbc.queryForMap(
                """
                SELECT days_of_week, is_seed FROM showtime_templates
                WHERE movie_id = ? AND room_id = ? AND start_time = '18:00'
                """,
                movieId,
                roomId);
        assertThat(((Number) row.get("days_of_week")).intValue()).isEqualTo(1);
        assertThat(row.get("is_seed")).isEqualTo(false);
    }

    private TemplateSeedLoader loader() {
        return new TemplateSeedLoader(new DefaultResourceLoader(), catalog, roomNames, templates, objectMapper);
    }

    private long movie(String slug) {
        List<Long> ids = jdbc.query("SELECT id FROM movies WHERE slug = ?", (rs, row) -> rs.getLong(1), slug);
        if (!ids.isEmpty()) {
            return ids.get(0);
        }
        return insertMovie(slug, 120, MovieStatus.NOW_SHOWING);
    }

    private long room(String name) {
        List<Long> ids = jdbc.query(
                "SELECT id FROM rooms WHERE name = ? AND is_active = true ORDER BY id",
                (rs, row) -> rs.getLong(1),
                name);
        if (ids.size() > 1) {
            throw new IllegalStateException(name);
        }
        if (ids.size() == 1) {
            return ids.get(0);
        }
        return insertRoom(name, 15);
    }

    private int templateCount(long movieId) {
        return jdbc.queryForObject("SELECT count(*) FROM showtime_templates WHERE movie_id = ?", Integer.class, movieId);
    }
}

package com.cinebot.schedule.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.cinebot.cinema.application.LayoutRow;
import com.cinebot.common.domain.MovieStatus;
import com.cinebot.common.domain.SeatType;
import com.cinebot.schedule.ScheduleIntegrationTest;
import java.time.LocalTime;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class RollingWindowGuardTest extends ScheduleIntegrationTest {

    @Autowired
    private WindowDayMarker marker;

    @Test
    void firstRequestOfAnUnmarkedDayGeneratesOnce() throws Exception {
        String slug = uniqueSlug("guard");
        long movieId = insertMovie(slug, 80, MovieStatus.NOW_SHOWING);
        registerMovie(movieId, slug, 80, MovieStatus.NOW_SHOWING, "VI", "EN");
        long roomId = insertRoom(slug, 15);
        registerRoom(roomId, slug, 15, java.util.List.of(
                new LayoutRow("A", SeatType.SINGLE, insertSingleRow(roomId, "A", 8))));
        saveTemplate(movieId, roomId, LocalTime.of(23, 0), "MON", "TUE", "WED", "THU", "FRI", "SAT", "SUN");
        marker.mark(cinemaTime.today().minusDays(1));
        try {
            mockMvc.perform(get("/api/movies/{slug}/showtimes", slug))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.movieSlug").value(slug));
            int rows = jdbc.queryForObject(
                    "SELECT count(*) FROM showtimes WHERE movie_id = ?", Integer.class, movieId);
            assertThat(rows).isPositive();
            mockMvc.perform(get("/api/movies/{slug}/showtimes", slug)).andExpect(status().isOk());
            assertThat(jdbc.queryForObject(
                    "SELECT count(*) FROM showtimes WHERE movie_id = ?", Integer.class, movieId)).isEqualTo(rows);
            assertThat(marker.current()).isEqualTo(cinemaTime.today());
        } finally {
            jdbc.update("UPDATE showtime_templates SET active = false WHERE room_id = ?", roomId);
        }
    }
}

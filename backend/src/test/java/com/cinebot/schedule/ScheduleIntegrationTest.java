package com.cinebot.schedule;

import com.cinebot.IntegrationTestBase;
import com.cinebot.catalog.application.MovieSchedulingInfo;
import com.cinebot.cinema.application.LayoutRow;
import com.cinebot.cinema.application.LayoutSeat;
import com.cinebot.cinema.application.RoomLayout;
import com.cinebot.common.domain.AgeRating;
import com.cinebot.common.domain.MovieStatus;
import com.cinebot.common.domain.SeatType;
import com.cinebot.common.time.CinemaTime;
import com.cinebot.schedule.application.ShowtimeInserter;
import com.cinebot.schedule.domain.DaysOfWeekMask;
import com.cinebot.schedule.infra.ScheduleProperties;
import com.cinebot.schedule.infra.ShowtimeRepository;
import com.cinebot.schedule.infra.ShowtimeTemplateEntity;
import com.cinebot.schedule.infra.ShowtimeTemplateRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

@Import(ScheduleTestDoubles.class)
public abstract class ScheduleIntegrationTest extends IntegrationTestBase {

    @Autowired
    protected JdbcTemplate jdbc;

    @Autowired
    protected FakeCatalog catalog;

    @Autowired
    protected FakeRooms rooms;

    @Autowired
    protected FakeSeatInventory holds;

    @Autowired
    protected ShowtimeTemplateRepository templates;

    @Autowired
    protected ShowtimeRepository showtimes;

    @Autowired
    protected ShowtimeInserter inserter;

    @Autowired
    protected ScheduleProperties properties;

    @Autowired
    protected CinemaTime cinemaTime;

    @Autowired
    protected MockMvc mockMvc;

    @Autowired
    protected ObjectMapper objectMapper;

    @BeforeEach
    void resetPorts() {
        catalog.clear();
        rooms.clear();
        holds.clear();
    }

    protected long insertMovie(String slug, int durationMin, MovieStatus status) {
        return jdbc.queryForObject(
                """
                INSERT INTO movies (slug, original_title, duration_min, age_rating, country_code, audio_language, status)
                VALUES (?, 'Probe', ?, 'T13', 'US', 'en', ?) RETURNING id
                """,
                Long.class,
                slug,
                durationMin,
                status.name());
    }

    protected long insertRoom(String name, int cleanupMinutes) {
        Long cinemaId = jdbc.queryForObject(
                "INSERT INTO cinemas (name, address, timezone) VALUES ('CineBot', '1 Test', 'Asia/Ho_Chi_Minh') RETURNING id",
                Long.class);
        return jdbc.queryForObject(
                "INSERT INTO rooms (cinema_id, name, cleanup_minutes, is_active) VALUES (?, ?, ?, true) RETURNING id",
                Long.class,
                cinemaId,
                name,
                cleanupMinutes);
    }

    protected LayoutSeat insertSeat(long roomId, String row, int number, SeatType type, boolean active) {
        Long id = jdbc.queryForObject(
                """
                INSERT INTO seats (room_id, row_label, seat_number, col_index, seat_type, is_active)
                VALUES (?, ?, ?, ?, ?, ?) RETURNING id
                """,
                Long.class,
                roomId,
                row,
                number,
                number,
                type.name(),
                active);
        return new LayoutSeat(id, row + number, number, number, type, active);
    }

    protected RoomLayout registerRoom(long roomId, String name, int cleanupMinutes, List<LayoutRow> rows) {
        int columns = 1;
        for (LayoutRow row : rows) {
            for (LayoutSeat seat : row.seats()) {
                columns = Math.max(columns, seat.col());
            }
        }
        RoomLayout layout = new RoomLayout(roomId, name, cleanupMinutes, columns, rows);
        rooms.put(layout);
        return layout;
    }

    protected void registerMovie(long id, String slug, int durationMin, MovieStatus status, String viTitle, String enTitle) {
        catalog.add(
                new MovieSchedulingInfo(id, slug, durationMin, status, AgeRating.T13),
                viTitle,
                enTitle,
                "https://cdn.example/poster.jpg",
                "https://cdn.example/backdrop.jpg");
    }

    protected ShowtimeTemplateEntity saveTemplate(long movieId, long roomId, LocalTime start, String... days) {
        return templates.save(new ShowtimeTemplateEntity(
                movieId, roomId, start, DaysOfWeekMask.fromTokens(List.of(days)), true));
    }

    protected List<LayoutSeat> insertSingleRow(long roomId, String label, int count) {
        List<LayoutSeat> seats = new ArrayList<>();
        for (int number = 1; number <= count; number++) {
            seats.add(insertSeat(roomId, label, number, SeatType.SINGLE, true));
        }
        return seats;
    }

    protected String uniqueSlug(String prefix) {
        return prefix + "-" + UUID.randomUUID().toString().substring(0, 8);
    }
}

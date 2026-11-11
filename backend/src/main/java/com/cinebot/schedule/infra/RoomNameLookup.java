package com.cinebot.schedule.infra;

import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * Rooms are seeded by catalogue (B2) and have no lookup port. Name matching stays in this module (task B3).
 */
@Component
public class RoomNameLookup {

    private final JdbcTemplate jdbc;

    public RoomNameLookup(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /**
     * @return the active room id, or empty when the name is missing or ambiguous
     */
    public java.util.Optional<Long> findActiveIdByName(String name) {
        List<Long> ids = jdbc.query(
                "SELECT id FROM rooms WHERE name = ? AND is_active = true ORDER BY id",
                (rs, rowNum) -> rs.getLong(1),
                name);
        if (ids.size() != 1) {
            return java.util.Optional.empty();
        }
        return java.util.Optional.of(ids.get(0));
    }
}

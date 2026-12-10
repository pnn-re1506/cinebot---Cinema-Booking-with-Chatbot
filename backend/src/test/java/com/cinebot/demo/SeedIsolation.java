package com.cinebot.demo;

import java.util.ArrayList;
import java.util.List;
import org.springframework.data.redis.core.Cursor;
import org.springframework.data.redis.core.ScanOptions;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.jdbc.core.JdbcTemplate;

public final class SeedIsolation {

    private SeedIsolation() {
    }

    public static void releaseCanonicalRoomNames(JdbcTemplate jdbc) {
        jdbc.update(
                """
                UPDATE rooms
                SET name = name || ' #' || id
                WHERE is_seed = false
                  AND name IN ('Room 1', 'Room 2', 'Room 3', 'Room 4', 'Room 5')
                """);
    }

    public static void evictCatalogueCache(StringRedisTemplate redis) {
        ScanOptions options = ScanOptions.scanOptions().match("cb:cat:*").count(200).build();
        try (Cursor<String> cursor = redis.scan(options)) {
            List<String> keys = new ArrayList<>();
            cursor.forEachRemaining(keys::add);
            if (!keys.isEmpty()) {
                redis.delete(keys);
            }
        }
    }
}

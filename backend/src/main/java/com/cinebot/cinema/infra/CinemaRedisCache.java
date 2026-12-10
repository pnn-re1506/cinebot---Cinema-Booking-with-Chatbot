package com.cinebot.cinema.infra;

import com.fasterxml.jackson.core.JacksonException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Duration;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

/** Cinema JSON cache. Redis failures fall through to PostgreSQL (ER-10a). */
@Component
public class CinemaRedisCache {

    public static final Duration TTL = Duration.ofSeconds(60);
    public static final String KEY = "cb:cat:cinema";

    private static final Logger log = LoggerFactory.getLogger(CinemaRedisCache.class);

    private final StringRedisTemplate redis;
    private final ObjectMapper objectMapper;

    public CinemaRedisCache(StringRedisTemplate redis, ObjectMapper objectMapper) {
        this.redis = redis;
        this.objectMapper = objectMapper;
    }

    public <T> Optional<T> read(Class<T> type) {
        try {
            String json = redis.opsForValue().get(KEY);
            if (json == null) {
                return Optional.empty();
            }
            return Optional.of(objectMapper.readValue(json, type));
        } catch (DataAccessException ex) {
            log.warn("Cinema cache read failed: {}", ex.getClass().getSimpleName());
            return Optional.empty();
        } catch (JacksonException ex) {
            log.warn("Cinema cache payload ignored");
            return Optional.empty();
        }
    }

    public void write(Object value) {
        try {
            redis.opsForValue().set(KEY, objectMapper.writeValueAsString(value), TTL);
        } catch (DataAccessException | JacksonException ex) {
            log.warn("Cinema cache write failed: {}", ex.getClass().getSimpleName());
        }
    }
}

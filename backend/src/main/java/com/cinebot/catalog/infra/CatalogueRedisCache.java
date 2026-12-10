package com.cinebot.catalog.infra;

import com.fasterxml.jackson.core.JacksonException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Duration;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

/** JSON values in Redis under {@code cb:}. A Redis failure is a cache miss (ER-10a). */
@Component
public class CatalogueRedisCache {

    public static final Duration TTL = Duration.ofSeconds(60);

    private static final Logger log = LoggerFactory.getLogger(CatalogueRedisCache.class);

    private final StringRedisTemplate redis;
    private final ObjectMapper objectMapper;

    public CatalogueRedisCache(StringRedisTemplate redis, ObjectMapper objectMapper) {
        this.redis = redis;
        this.objectMapper = objectMapper;
    }

    public <T> Optional<T> read(String key, Class<T> type) {
        String json = readRaw(key);
        if (json == null) {
            return Optional.empty();
        }
        try {
            return Optional.of(objectMapper.readValue(json, type));
        } catch (JacksonException ex) {
            log.warn("Catalogue cache payload ignored");
            return Optional.empty();
        }
    }

    public <T> Optional<T> read(String key, TypeReference<T> type) {
        String json = readRaw(key);
        if (json == null) {
            return Optional.empty();
        }
        try {
            return Optional.of(objectMapper.readValue(json, type));
        } catch (JacksonException ex) {
            log.warn("Catalogue cache payload ignored");
            return Optional.empty();
        }
    }

    public void write(String key, Object value) {
        try {
            redis.opsForValue().set(key, objectMapper.writeValueAsString(value), TTL);
        } catch (DataAccessException | JacksonException ex) {
            log.warn("Catalogue cache write failed: {}", ex.getClass().getSimpleName());
        }
    }

    private String readRaw(String key) {
        try {
            return redis.opsForValue().get(key);
        } catch (DataAccessException ex) {
            log.warn("Catalogue cache read failed: {}", ex.getClass().getSimpleName());
            return null;
        }
    }
}

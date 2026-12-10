package com.cinebot.catalog.api;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.cinebot.IntegrationTestBase;
import com.cinebot.demo.SeedIsolation;
import com.cinebot.demo.seed.CatalogueSeedLoader;
import java.time.Duration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.RedisConnectionFailureException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

class CatalogueRedisDownTest extends IntegrationTestBase {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private CatalogueSeedLoader loader;

    @MockitoBean
    private StringRedisTemplate redis;

    @BeforeEach
    void redisDown() {
        @SuppressWarnings("unchecked")
        ValueOperations<String, String> values = mock(ValueOperations.class);
        when(redis.opsForValue()).thenReturn(values);
        when(values.get(anyString())).thenThrow(new RedisConnectionFailureException("down"));
        doThrow(new RedisConnectionFailureException("down")).when(values).set(anyString(), anyString(), any(Duration.class));
        SeedIsolation.releaseCanonicalRoomNames(jdbc);
        loader.load();
    }

    @Test
    void catalogueIsServedFromPostgres() throws Exception {
        mockMvc.perform(get("/api/movies"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.slug == 'toy-story')].title").value(hasItem("Câu Chuyện Đồ Chơi")));
        mockMvc.perform(get("/api/movies/toy-story"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.slug").value("toy-story"));
        mockMvc.perform(get("/api/cinema"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("CineBot Lumière"));
        mockMvc.perform(get("/api/snacks"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.code == 'POPCORN_L')].discountedPrice").value(hasItem(79_000)));
    }
}

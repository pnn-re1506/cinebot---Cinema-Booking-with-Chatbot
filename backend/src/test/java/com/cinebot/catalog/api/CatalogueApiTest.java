package com.cinebot.catalog.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.cinebot.IntegrationTestBase;
import com.cinebot.catalog.application.CatalogApi;
import com.cinebot.common.domain.MovieStatus;
import com.cinebot.demo.SeedIsolation;
import com.cinebot.demo.seed.CatalogueSeedLoader;
import com.cinebot.membership.application.MembershipService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

@Import(CatalogueApiTest.MembershipStubConfig.class)
class CatalogueApiTest extends IntegrationTestBase {

    private static final List<String> NOW_SHOWING = List.of(
            "man-on-fire",
            "remember-the-titans",
            "the-matrix",
            "toy-story",
            "pulp-fiction",
            "forrest-gump",
            "the-lion-king",
            "jurassic-park",
            "home-alone",
            "big");

    private static final List<String> COMING_SOON = List.of(
            "my-neighbor-totoro", "cast-away", "the-green-mile", "training-day", "saving-private-ryan");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private StringRedisTemplate redis;

    @Autowired
    private CatalogueSeedLoader loader;

    @Autowired
    private StubMembership membership;

    @BeforeEach
    void seed() {
        SeedIsolation.releaseCanonicalRoomNames(jdbc);
        loader.load();
        SeedIsolation.evictCatalogueCache(redis);
        membership.percent = 0;
        jdbc.update(
                """
                INSERT INTO movies (slug, original_title, duration_min, age_rating, country_code, audio_language, status, is_seed)
                VALUES ('ended-probe', 'Ended Probe', 90, 'T13', 'US', 'en', 'ENDED', false)
                ON CONFLICT (slug) DO UPDATE SET status = 'ENDED'
                """);
        jdbc.update(
                """
                INSERT INTO snacks (code, price, is_combo, active, sort_order, is_seed)
                VALUES ('INACTIVE_PROBE', 1000, false, false, 0, false)
                ON CONFLICT (code) DO UPDATE SET active = false
                """);
    }

    @Test
    void listMatchesContractOrderingLocaleAndFilters() throws Exception {
        String body = mockMvc.perform(get("/api/movies"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andReturn()
                .getResponse()
                .getContentAsString();
        assertThat(slugs(body, NOW_SHOWING)).containsExactlyElementsOf(NOW_SHOWING);
        assertThat(body).doesNotContain("ended-probe");
        assertThat(body).doesNotContain("my-neighbor-totoro");

        JsonNode toy = movie(body, "toy-story");
        assertThat(toy.get("title").asText()).isEqualTo("Câu Chuyện Đồ Chơi");
        assertThat(toy.get("originalTitle").asText()).isEqualTo("Toy Story");
        assertThat(toy.get("status").asText()).isEqualTo("NOW_SHOWING");
        assertThat(toy.get("ageRating").asText()).isEqualTo("P");
        assertThat(toy.get("durationMin").asInt()).isEqualTo(81);
        assertThat(toy.get("countryCode").asText()).isEqualTo("US");
        assertThat(toy.get("audioLanguage").asText()).isEqualTo("en");
        assertThat(toy.get("subtitleLanguage").asText()).isEqualTo("vi");
        assertThat(toy.get("releaseDate").asText()).isEqualTo("1995-11-22");
        assertThat(toy.get("posterUrl").asText())
                .isEqualTo("https://image.tmdb.org/t/p/w500/uXDfjJbdP4ijW5hWSBrPrlKpxab.jpg");
        assertThat(toy.get("directors").get(0).asText()).isEqualTo("John Lasseter");
        assertThat(toy.has("cast")).isFalse();

        String english = mockMvc.perform(get("/api/movies").header(HttpHeaders.ACCEPT_LANGUAGE, "en"))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
        assertThat(movie(english, "toy-story").get("title").asText()).isEqualTo("Toy Story");
        assertThat(movie(english, "toy-story").get("genres").get(0).get("name").asText()).isEqualTo("Animation");

        String french = mockMvc.perform(get("/api/movies").header(HttpHeaders.ACCEPT_LANGUAGE, "fr"))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
        assertThat(movie(french, "toy-story").get("title").asText()).isEqualTo("Câu Chuyện Đồ Chơi");

        String soon = mockMvc.perform(get("/api/movies").param("status", "COMING_SOON"))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
        assertThat(slugs(soon, COMING_SOON)).containsExactlyElementsOf(COMING_SOON);

        String action = mockMvc.perform(get("/api/movies").param("genre", "action"))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
        assertThat(slugs(action, NOW_SHOWING)).containsExactly("man-on-fire", "the-matrix");

        mockMvc.perform(get("/api/movies").param("genre", "no-such-genre"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
        assertThat(redis.hasKey(CatalogApi.moviesKey(MovieStatus.NOW_SHOWING, "action", "vi"))).isTrue();
        assertThat(redis.hasKey(CatalogApi.moviesKey(MovieStatus.NOW_SHOWING, "no-such-genre", "vi"))).isFalse();
        mockMvc.perform(get("/api/movies").param("status", "ENDED"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));

        Long ttl = redis.getExpire(CatalogApi.moviesKey(MovieStatus.NOW_SHOWING, null, "vi"), TimeUnit.SECONDS);
        assertThat(ttl).isBetween(1L, 60L);
    }

    @Test
    void detailReturnsTheContractAndHidesEndedMovies() throws Exception {
        String body = mockMvc.perform(get("/api/movies/the-matrix").header(HttpHeaders.ACCEPT_LANGUAGE, "en"))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
        JsonNode movie = objectMapper.readTree(body);
        assertThat(movie.get("title").asText()).isEqualTo("The Matrix");
        assertThat(movie.get("ageRating").asText()).isEqualTo("T16");
        assertThat(movie.get("durationMin").asInt()).isEqualTo(136);
        assertThat(names(movie.get("genres"))).containsExactly("action", "sci-fi");
        assertThat(names(movie.get("directors"))).containsExactly("Lana Wachowski", "Lilly Wachowski");
        assertThat(names(movie.get("cast"))).containsExactly("Keanu Reeves", "Laurence Fishburne", "Carrie-Anne Moss");
        assertThat(movie.get("trailerYoutubeId").asText()).isEqualTo("tGgCqGm_6Hs");
        assertThat(movie.get("backdropUrl").asText())
                .isEqualTo("https://image.tmdb.org/t/p/w1280/tlm8UkiQsitc8rSuIAscQDCnP8d.jpg");

        String vietnamese = mockMvc.perform(get("/api/movies/forrest-gump"))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
        JsonNode gump = objectMapper.readTree(vietnamese);
        assertThat(names(gump.get("genres"))).containsExactly("drama", "romance", "comedy");
        assertThat(gump.get("synopsis").asText()).isEqualTo(
                "Một người đàn ông tốt bụng với cách nhìn đời giản dị đi qua nhiều thập kỷ lịch sử nước Mỹ, nhưng chưa bao giờ quên mối tình thơ ấu Jenny.");

        String totoro = mockMvc.perform(get("/api/movies/my-neighbor-totoro").header(HttpHeaders.ACCEPT_LANGUAGE, "en"))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
        JsonNode node = objectMapper.readTree(totoro);
        assertThat(node.get("countryCode").asText()).isEqualTo("JP");
        assertThat(node.get("audioLanguage").asText()).isEqualTo("ja");
        assertThat(node.get("title").asText()).isEqualTo("My Neighbor Totoro");

        mockMvc.perform(get("/api/movies/ended-probe"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));
        mockMvc.perform(get("/api/movies/missing-movie-slug"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));
    }

    @Test
    void cinemaReturnsTheSeedRooms() throws Exception {
        String body = mockMvc.perform(get("/api/cinema"))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
        JsonNode cinema = objectMapper.readTree(body);
        assertThat(cinema.get("name").asText()).isEqualTo("CineBot Lumière");
        assertThat(cinema.get("address").asText()).isEqualTo("123 Đường Demo, Quận 1, TP.HCM");
        assertThat(cinema.get("phone").asText()).isEqualTo("028 0000 0000");
        assertThat(cinema.get("timezone").asText()).isEqualTo("Asia/Ho_Chi_Minh");
        assertThat(cinema.get("openingHours").asText()).isEqualTo("08:30 \u2013 24:00");
        assertThat(cinema.get("mapUrl").isNull()).isTrue();
        assertThat(cinema.get("demoMode").asBoolean()).isFalse();
        JsonNode rooms = cinema.get("rooms");
        assertThat(rooms).hasSize(5);
        assertRoom(rooms.get(0), "Room 1", 160, 8, 176);
        assertRoom(rooms.get(1), "Room 2", 126, 7, 140);
        assertRoom(rooms.get(2), "Room 3", 96, 6, 108);
        assertRoom(rooms.get(3), "Room 4", 96, 6, 108);
        assertRoom(rooms.get(4), "Room 5", 60, 5, 70);
        Long ttl = redis.getExpire("cb:cat:cinema", TimeUnit.SECONDS);
        assertThat(ttl).isBetween(1L, 60L);
    }

    @Test
    void snacksApplyTheMembershipDiscountAfterTheCache() throws Exception {
        String plain = mockMvc.perform(get("/api/snacks"))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
        JsonNode rows = objectMapper.readTree(plain);
        assertThat(codes(rows)).containsExactly(
                "COMBO_SOLO", "COMBO_COUPLE", "POPCORN_M", "POPCORN_L", "DRINK_L", "WATER");
        assertThat(plain).doesNotContain("INACTIVE_PROBE");
        JsonNode popcorn = snack(rows, "POPCORN_L");
        assertThat(popcorn.get("isCombo").asBoolean()).isFalse();
        assertThat(popcorn.get("price").asLong()).isEqualTo(79_000);
        assertThat(popcorn.get("discountedPrice").asLong()).isEqualTo(79_000);
        assertThat(popcorn.get("discountPct").asInt()).isZero();
        assertThat(popcorn.get("description").isNull()).isTrue();
        assertThat(popcorn.get("imageUrl").isNull()).isTrue();
        assertThat(snack(rows, "COMBO_SOLO").get("isCombo").asBoolean()).isTrue();
        assertThat(snack(rows, "WATER").get("description").asText()).isEqualTo("500 ml");
        assertThat(snack(rows, "COMBO_SOLO").get("name").asText()).isEqualTo("Combo Solo");

        membership.percent = 15;
        String discounted = mockMvc.perform(get("/api/snacks"))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
        JsonNode vip = objectMapper.readTree(discounted);
        assertThat(snack(vip, "POPCORN_L").get("name").asText()).isEqualTo("Bắp rang bơ (L)");
        assertThat(snack(vip, "POPCORN_L").get("discountedPrice").asLong()).isEqualTo(67_000);
        assertThat(snack(vip, "POPCORN_L").get("discountPct").asInt()).isEqualTo(15);
        assertThat(snack(vip, "POPCORN_L").get("price").asLong()).isEqualTo(79_000);

        String english = mockMvc.perform(get("/api/snacks").header(HttpHeaders.ACCEPT_LANGUAGE, "en"))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
        assertThat(snack(objectMapper.readTree(english), "COMBO_SOLO").get("name").asText()).isEqualTo("Solo Combo");
    }

    @Test
    void cachedListSurvivesATitleChangeUntilEvicted() throws Exception {
        mockMvc.perform(get("/api/movies/toy-story")).andExpect(status().isOk());
        jdbc.update(
                """
                UPDATE movie_translations SET title = 'Cached Probe'
                WHERE locale = 'vi' AND movie_id = (SELECT id FROM movies WHERE slug = 'toy-story')
                """);
        try {
            String cached = mockMvc.perform(get("/api/movies/toy-story"))
                    .andExpect(status().isOk())
                    .andReturn()
                    .getResponse()
                    .getContentAsString();
            assertThat(objectMapper.readTree(cached).get("title").asText()).isEqualTo("Câu Chuyện Đồ Chơi");
            SeedIsolation.evictCatalogueCache(redis);
            String fresh = mockMvc.perform(get("/api/movies/toy-story"))
                    .andExpect(status().isOk())
                    .andReturn()
                    .getResponse()
                    .getContentAsString();
            assertThat(objectMapper.readTree(fresh).get("title").asText()).isEqualTo("Cached Probe");
        } finally {
            jdbc.update(
                    """
                    UPDATE movie_translations SET title = 'Câu Chuyện Đồ Chơi'
                    WHERE locale = 'vi' AND movie_id = (SELECT id FROM movies WHERE slug = 'toy-story')
                    """);
            SeedIsolation.evictCatalogueCache(redis);
        }
    }

    private static void assertRoom(JsonNode room, String name, int singles, int couples, int people) {
        assertThat(room.get("name").asText()).isEqualTo(name);
        assertThat(room.get("singleSeats").asInt()).isEqualTo(singles);
        assertThat(room.get("coupleSeats").asInt()).isEqualTo(couples);
        assertThat(room.get("capacityPeople").asInt()).isEqualTo(people);
    }

    private List<String> slugs(String body, List<String> known) throws Exception {
        List<String> slugs = new ArrayList<>();
        for (JsonNode node : objectMapper.readTree(body)) {
            String slug = node.get("slug").asText();
            if (known.contains(slug)) {
                slugs.add(slug);
            }
        }
        return slugs;
    }

    private JsonNode movie(String body, String slug) throws Exception {
        for (JsonNode node : objectMapper.readTree(body)) {
            if (slug.equals(node.get("slug").asText())) {
                return node;
            }
        }
        throw new AssertionError(slug);
    }

    private static JsonNode snack(JsonNode rows, String code) {
        for (JsonNode node : rows) {
            if (code.equals(node.get("code").asText())) {
                return node;
            }
        }
        throw new AssertionError(code);
    }

    private static List<String> codes(JsonNode rows) {
        List<String> codes = new ArrayList<>();
        for (JsonNode node : rows) {
            codes.add(node.get("code").asText());
        }
        return codes;
    }

    private static List<String> names(JsonNode array) {
        List<String> names = new ArrayList<>();
        for (JsonNode node : array) {
            names.add(node.isTextual() ? node.asText() : node.get("code").asText());
        }
        return names;
    }

    @TestConfiguration
    static class MembershipStubConfig {

        @Bean
        @Primary
        StubMembership stubMembership() {
            return new StubMembership();
        }
    }

    static final class StubMembership implements MembershipService {

        private int percent;

        @Override
        public long earn(long userId, UUID bookingId, long ticketSubtotal, Instant at) {
            return 0;
        }

        @Override
        public void reverse(UUID bookingId, Instant at) {
        }

        @Override
        public int snackDiscountPct(Long userIdOrNull, Instant at) {
            return percent;
        }
    }
}

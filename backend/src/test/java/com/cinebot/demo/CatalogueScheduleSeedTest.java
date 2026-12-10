package com.cinebot.demo;

import static org.assertj.core.api.Assertions.assertThat;

import com.cinebot.IntegrationTestBase;
import com.cinebot.catalog.application.CatalogQueryService;
import com.cinebot.common.time.CinemaTime;
import com.cinebot.demo.seed.CatalogueSeedLoader;
import com.cinebot.schedule.application.RollingShowtimeGenerator;
import com.cinebot.schedule.infra.RoomNameLookup;
import com.cinebot.schedule.infra.ScheduleProperties;
import com.cinebot.schedule.infra.ShowtimeTemplateRepository;
import com.cinebot.schedule.infra.TemplateSeedLoader;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.DefaultResourceLoader;
import org.springframework.core.io.FileSystemResource;
import org.springframework.jdbc.core.JdbcTemplate;

class CatalogueScheduleSeedTest extends IntegrationTestBase {

    private static final Map<String, Integer> SLOTS_PER_DAY = Map.ofEntries(
            Map.entry("toy-story", 3),
            Map.entry("the-lion-king", 2),
            Map.entry("big", 2),
            Map.entry("remember-the-titans", 3),
            Map.entry("home-alone", 3),
            Map.entry("forrest-gump", 4),
            Map.entry("jurassic-park", 3),
            Map.entry("man-on-fire", 3),
            Map.entry("the-matrix", 3),
            Map.entry("pulp-fiction", 3));

    private static final String[] COMING_SOON = {
            "my-neighbor-totoro", "cast-away", "the-green-mile", "training-day", "saving-private-ryan"
    };

    @Autowired
    private CatalogueSeedLoader loader;

    @Autowired
    private CatalogQueryService catalog;

    @Autowired
    private RoomNameLookup roomNames;

    @Autowired
    private ShowtimeTemplateRepository templates;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private RollingShowtimeGenerator generator;

    @Autowired
    private ScheduleProperties properties;

    @Autowired
    private CinemaTime cinemaTime;

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void seedTemplatesFillTheWindowForNowShowingOnly() {
        SeedIsolation.releaseCanonicalRoomNames(jdbc);
        loader.load();
        Path path = Path.of("src/main/resources/seed/templates.json");
        assertThat(Files.exists(path)).isTrue();
        new TemplateSeedLoader(new DefaultResourceLoader(), catalog, roomNames, templates, objectMapper)
                .load(new FileSystemResource(path));

        Integer templateCount = jdbc.queryForObject(
                """
                SELECT count(*) FROM showtime_templates t
                JOIN movies m ON m.id = t.movie_id
                WHERE m.is_seed = true
                """,
                Integer.class);
        assertThat(templateCount).isEqualTo(29);

        generator.generateWindow();
        int days = properties.getWindowDays();
        LocalDate today = cinemaTime.today();
        Instant from = today.atStartOfDay(cinemaTime.zone()).toInstant();
        Instant to = today.plusDays(days).atStartOfDay(cinemaTime.zone()).toInstant();
        for (Map.Entry<String, Integer> slot : SLOTS_PER_DAY.entrySet()) {
            assertThat(showtimes(slot.getKey(), from, to)).isEqualTo(slot.getValue() * days);
        }
        for (String slug : COMING_SOON) {
            assertThat(count(
                    "SELECT count(*) FROM showtimes s JOIN movies m ON m.id = s.movie_id WHERE m.slug = ?",
                    slug)).isZero();
        }
        assertThat(generator.generateWindow()).isZero();
        assertThat(showtimes("forrest-gump", from, to)).isEqualTo(4 * days);
    }

    private int showtimes(String slug, Instant from, Instant to) {
        return jdbc.queryForObject(
                """
                SELECT count(*) FROM showtimes s
                JOIN movies m ON m.id = s.movie_id
                WHERE m.slug = ? AND s.status = 'SCHEDULED' AND s.starts_at >= ? AND s.starts_at < ?
                """,
                Integer.class,
                slug,
                Timestamp.from(from),
                Timestamp.from(to));
    }

    private int count(String sql, String slug) {
        return jdbc.queryForObject(sql, Integer.class, slug);
    }
}

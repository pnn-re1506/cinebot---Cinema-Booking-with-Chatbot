package com.cinebot.schedule.infra;

import com.cinebot.catalog.application.CatalogQueryService;
import com.cinebot.catalog.application.MovieSchedulingInfo;
import com.cinebot.schedule.domain.DaysOfWeekMask;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.io.InputStream;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.Resource;
import org.springframework.core.io.ResourceLoader;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Loads {@code classpath:seed/templates.json} for the local and demo profiles. Absent file: one log line and return.
 * B2 owns the file; this loader owns the rows ({@code is_seed = true}).
 * Ordered last so the catalogue seed (movies and rooms) can run first.
 */
@Component
@Profile({"local", "demo"})
@Order(Ordered.LOWEST_PRECEDENCE)
public class TemplateSeedLoader implements ApplicationRunner {

    static final String LOCATION = "classpath:seed/templates.json";

    private static final Logger log = LoggerFactory.getLogger(TemplateSeedLoader.class);
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");

    private final ResourceLoader resourceLoader;
    private final CatalogQueryService catalog;
    private final RoomNameLookup rooms;
    private final ShowtimeTemplateRepository templates;
    private final ObjectMapper objectMapper;

    public TemplateSeedLoader(
            ResourceLoader resourceLoader,
            CatalogQueryService catalog,
            RoomNameLookup rooms,
            ShowtimeTemplateRepository templates,
            ObjectMapper objectMapper) {
        this.resourceLoader = resourceLoader;
        this.catalog = catalog;
        this.rooms = rooms;
        this.templates = templates;
        this.objectMapper = objectMapper;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        load(resourceLoader.getResource(LOCATION));
    }

    public void load(Resource resource) {
        if (!resource.exists()) {
            log.info("No seed/templates.json on the classpath; template seed skipped");
            return;
        }
        List<TemplateSeedEntry> entries = read(resource);
        for (TemplateSeedEntry entry : entries) {
            apply(entry);
        }
    }

    private void apply(TemplateSeedEntry entry) {
        if (entry.movieSlug() == null || entry.room() == null || entry.startTime() == null
                || entry.daysOfWeek() == null || entry.daysOfWeek().isEmpty()) {
            log.warn("Skipping template seed with missing fields");
            return;
        }
        LocalTime start;
        short days;
        try {
            start = LocalTime.parse(entry.startTime(), TIME);
            days = DaysOfWeekMask.fromTokens(entry.daysOfWeek());
        } catch (DateTimeParseException | IllegalArgumentException ex) {
            log.warn("Skipping template seed slug={} room={} because the time or days are not in the seed format",
                    entry.movieSlug(), entry.room());
            return;
        }
        if (days == 0) {
            log.warn("Skipping template seed slug={} room={} because no days are set", entry.movieSlug(), entry.room());
            return;
        }
        Optional<MovieSchedulingInfo> movie = catalog.findMovieBySlug(entry.movieSlug());
        if (movie.isEmpty()) {
            log.warn("Skipping template seed for unknown movie slug={}", entry.movieSlug());
            return;
        }
        Optional<Long> roomId = rooms.findActiveIdByName(entry.room());
        if (roomId.isEmpty()) {
            log.warn("Skipping template seed for unknown room name={}", entry.room());
            return;
        }
        long movieId = movie.get().id();
        Optional<ShowtimeTemplateEntity> existing = templates.findByMovieIdAndRoomIdAndStartTime(
                movieId, roomId.get(), start);
        if (existing.isPresent()) {
            ShowtimeTemplateEntity row = existing.get();
            if (!row.isSeed()) {
                log.warn("Skipping seed template that matches a manual template movieId={} roomId={}", movieId, roomId.get());
                return;
            }
            row.setDaysOfWeek(days);
            row.setActive(true);
            templates.saveAndFlush(row);
            return;
        }
        templates.saveAndFlush(new ShowtimeTemplateEntity(movieId, roomId.get(), start, days, true));
    }

    private List<TemplateSeedEntry> read(Resource resource) {
        try (InputStream in = resource.getInputStream()) {
            return objectMapper.readValue(in, new TypeReference<List<TemplateSeedEntry>>() {});
        } catch (IOException ex) {
            throw new IllegalStateException("seed/templates.json could not be read", ex);
        }
    }

    public record TemplateSeedEntry(String movieSlug, String room, String startTime, List<String> daysOfWeek) {
    }
}

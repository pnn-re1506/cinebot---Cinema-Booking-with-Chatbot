package com.cinebot.demo.seed;

import com.cinebot.catalog.application.CatalogSeeder;
import com.cinebot.catalog.application.GenreSeed;
import com.cinebot.catalog.application.MovieSeed;
import com.cinebot.catalog.application.SnackSeed;
import com.cinebot.cinema.application.CinemaSeed;
import com.cinebot.cinema.application.CinemaSeeder;
import com.cinebot.cinema.application.RoomSeed;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.Resource;
import org.springframework.core.io.ResourceLoader;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Idempotent catalogue seed. Inserts by natural key and does not update rows that already exist. */
@Service
public class CatalogueSeedLoader {

    static final String CINEMA = "classpath:seed/cinema.json";
    static final String ROOMS = "classpath:seed/rooms.json";
    static final String GENRES = "classpath:seed/genres.json";
    static final String MOVIES = "classpath:seed/movies.json";
    static final String SNACKS = "classpath:seed/snacks.json";

    private static final Logger log = LoggerFactory.getLogger(CatalogueSeedLoader.class);

    private final ResourceLoader resources;
    private final ObjectMapper objectMapper;
    private final CinemaSeeder cinemas;
    private final CatalogSeeder catalog;

    public CatalogueSeedLoader(
            ResourceLoader resources,
            ObjectMapper objectMapper,
            CinemaSeeder cinemas,
            CatalogSeeder catalog) {
        this.resources = resources;
        this.objectMapper = objectMapper;
        this.cinemas = cinemas;
        this.catalog = catalog;
    }

    @Transactional
    public void load() {
        CinemaSeed cinema = read(CINEMA, CinemaSeed.class);
        List<RoomSeed> rooms = read(ROOMS, new TypeReference<List<RoomSeed>>() {
        });
        List<GenreSeed> genres = read(GENRES, new TypeReference<List<GenreSeed>>() {
        });
        List<MovieSeed> movies = read(MOVIES, new TypeReference<List<MovieSeed>>() {
        });
        List<SnackSeed> snacks = read(SNACKS, new TypeReference<List<SnackSeed>>() {
        });
        cinemas.seed(cinema, rooms);
        catalog.seed(genres, movies, snacks);
        log.info("Catalogue seed applied");
    }

    private <T> T read(String location, Class<T> type) {
        try (InputStream in = stream(location)) {
            return objectMapper.readValue(in, type);
        } catch (IOException ex) {
            throw new IllegalStateException("unreadable " + location, ex);
        }
    }

    private <T> T read(String location, TypeReference<T> type) {
        try (InputStream in = stream(location)) {
            return objectMapper.readValue(in, type);
        } catch (IOException ex) {
            throw new IllegalStateException("unreadable " + location, ex);
        }
    }

    private InputStream stream(String location) throws IOException {
        Resource resource = resources.getResource(location);
        if (!resource.exists()) {
            throw new IllegalStateException("missing " + location);
        }
        return resource.getInputStream();
    }
}

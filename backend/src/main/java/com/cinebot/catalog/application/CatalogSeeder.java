package com.cinebot.catalog.application;

import com.cinebot.catalog.domain.CatalogLocales;
import com.cinebot.catalog.domain.CreditRole;
import com.cinebot.catalog.infra.GenreEntity;
import com.cinebot.catalog.infra.GenreRepository;
import com.cinebot.catalog.infra.GenreTranslationEntity;
import com.cinebot.catalog.infra.GenreTranslationRepository;
import com.cinebot.catalog.infra.MovieCreditEntity;
import com.cinebot.catalog.infra.MovieCreditRepository;
import com.cinebot.catalog.infra.MovieEntity;
import com.cinebot.catalog.infra.MovieGenreEntity;
import com.cinebot.catalog.infra.MovieGenreRepository;
import com.cinebot.catalog.infra.MovieRepository;
import com.cinebot.catalog.infra.MovieTranslationEntity;
import com.cinebot.catalog.infra.MovieTranslationRepository;
import com.cinebot.catalog.infra.SnackEntity;
import com.cinebot.catalog.infra.SnackRepository;
import com.cinebot.catalog.infra.SnackTranslationEntity;
import com.cinebot.catalog.infra.SnackTranslationRepository;
import com.cinebot.common.domain.MovieStatus;
import com.cinebot.common.time.CinemaTime;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;

/** Inserts genres, movies and snacks when their natural key is absent. */
@Service
public class CatalogSeeder {

    private static final String POSTER_PREFIX = "https://image.tmdb.org/t/p/w500/";
    private static final String BACKDROP_PREFIX = "https://image.tmdb.org/t/p/w1280/";

    private final GenreRepository genres;
    private final GenreTranslationRepository genreTranslations;
    private final MovieRepository movies;
    private final MovieTranslationRepository movieTranslations;
    private final MovieGenreRepository movieGenres;
    private final MovieCreditRepository credits;
    private final SnackRepository snacks;
    private final SnackTranslationRepository snackTranslations;
    private final CinemaTime cinemaTime;

    public CatalogSeeder(
            GenreRepository genres,
            GenreTranslationRepository genreTranslations,
            MovieRepository movies,
            MovieTranslationRepository movieTranslations,
            MovieGenreRepository movieGenres,
            MovieCreditRepository credits,
            SnackRepository snacks,
            SnackTranslationRepository snackTranslations,
            CinemaTime cinemaTime) {
        this.genres = genres;
        this.genreTranslations = genreTranslations;
        this.movies = movies;
        this.movieTranslations = movieTranslations;
        this.movieGenres = movieGenres;
        this.credits = credits;
        this.snacks = snacks;
        this.snackTranslations = snackTranslations;
        this.cinemaTime = cinemaTime;
    }

    public void seed(List<GenreSeed> genreSeeds, List<MovieSeed> movieSeeds, List<SnackSeed> snackSeeds) {
        if (genreSeeds == null || movieSeeds == null || snackSeeds == null) {
            throw new IllegalStateException("seed");
        }
        Map<String, Long> genreIds = new HashMap<>();
        for (GenreSeed seed : genreSeeds) {
            genreIds.put(required(seed.code(), "genre"), insertGenre(seed));
        }
        for (MovieSeed seed : movieSeeds) {
            insertMovie(seed, genreIds);
        }
        for (SnackSeed seed : snackSeeds) {
            insertSnack(seed);
        }
    }

    private long insertGenre(GenreSeed seed) {
        if (seed.names() == null || blank(seed.names().vi()) || blank(seed.names().en())) {
            throw new IllegalStateException("genre " + seed.code());
        }
        return genres.findByCode(seed.code()).map(GenreEntity::getId).orElseGet(() -> {
            GenreEntity saved = genres.saveAndFlush(new GenreEntity(seed.code(), true));
            genreTranslations.save(new GenreTranslationEntity(saved.getId(), CatalogLocales.VI, seed.names().vi()));
            genreTranslations.save(new GenreTranslationEntity(saved.getId(), CatalogLocales.EN, seed.names().en()));
            return saved.getId();
        });
    }

    private void insertMovie(MovieSeed seed, Map<String, Long> genreIds) {
        required(seed.slug(), "slug");
        required(seed.originalTitle(), "originalTitle " + seed.slug());
        if (seed.titles() == null || !seed.originalTitle().equals(seed.titles().en()) || blank(seed.titles().vi())) {
            throw new IllegalStateException("en title " + seed.slug());
        }
        if (seed.synopses() == null || blank(seed.synopses().vi()) || blank(seed.synopses().en())) {
            throw new IllegalStateException("synopsis " + seed.slug());
        }
        if (seed.genres() == null || seed.genres().isEmpty()
                || seed.directors() == null || seed.directors().isEmpty()
                || seed.cast() == null || seed.cast().isEmpty()) {
            throw new IllegalStateException("credits " + seed.slug());
        }
        if (movies.findBySlug(seed.slug()).isPresent()) {
            return;
        }
        LocalDate releaseDate = seed.releaseDate();
        Integer offset = null;
        if (seed.status() == MovieStatus.COMING_SOON) {
            if (seed.releaseOffsetDays() == null) {
                throw new IllegalStateException("releaseOffsetDays " + seed.slug());
            }
            offset = seed.releaseOffsetDays();
            releaseDate = cinemaTime.today().plusDays(offset);
        } else if (releaseDate == null) {
            throw new IllegalStateException("releaseDate " + seed.slug());
        }
        MovieEntity saved = movies.saveAndFlush(new MovieEntity(
                seed.slug(),
                seed.originalTitle(),
                seed.durationMin(),
                seed.ageRating(),
                required(seed.countryCode(), "country " + seed.slug()),
                required(seed.audioLanguage(), "audio " + seed.slug()),
                required(seed.subtitleLanguage(), "subtitle " + seed.slug()),
                releaseDate,
                offset,
                seed.status(),
                POSTER_PREFIX + required(seed.poster(), "poster " + seed.slug()) + ".jpg",
                BACKDROP_PREFIX + required(seed.backdrop(), "backdrop " + seed.slug()) + ".jpg",
                required(seed.trailerYoutubeId(), "trailer " + seed.slug()),
                true));
        long movieId = saved.getId();
        movieTranslations.save(new MovieTranslationEntity(
                movieId, CatalogLocales.VI, seed.titles().vi(), seed.synopses().vi()));
        movieTranslations.save(new MovieTranslationEntity(
                movieId, CatalogLocales.EN, seed.titles().en(), seed.synopses().en()));
        for (int index = 0; index < seed.genres().size(); index++) {
            String code = seed.genres().get(index);
            Long genreId = genreIds.get(code);
            if (genreId == null) {
                throw new IllegalStateException("genre " + code);
            }
            movieGenres.save(new MovieGenreEntity(movieId, genreId, index));
        }
        insertCredits(movieId, CreditRole.DIRECTOR, seed.directors());
        insertCredits(movieId, CreditRole.CAST, seed.cast());
    }

    private void insertCredits(long movieId, CreditRole role, List<String> people) {
        for (int index = 0; index < people.size(); index++) {
            credits.save(new MovieCreditEntity(movieId, role, required(people.get(index), "credit"), index));
        }
    }

    private void insertSnack(SnackSeed seed) {
        required(seed.code(), "snack");
        if (seed.price() < 0 || seed.names() == null || blank(seed.names().vi()) || blank(seed.names().en())) {
            throw new IllegalStateException("snack " + seed.code());
        }
        if (snacks.findByCode(seed.code()).isPresent()) {
            return;
        }
        SnackEntity saved = snacks.saveAndFlush(
                new SnackEntity(seed.code(), seed.price(), null, seed.combo(), true, seed.sortOrder(), true));
        String viDescription = seed.descriptions() == null ? null : seed.descriptions().vi();
        String enDescription = seed.descriptions() == null ? null : seed.descriptions().en();
        snackTranslations.save(new SnackTranslationEntity(saved.getId(), CatalogLocales.VI, seed.names().vi(), viDescription));
        snackTranslations.save(new SnackTranslationEntity(saved.getId(), CatalogLocales.EN, seed.names().en(), enDescription));
    }

    private static String required(String value, String field) {
        if (blank(value)) {
            throw new IllegalStateException(field);
        }
        return value;
    }

    private static boolean blank(String value) {
        return value == null || value.isBlank();
    }
}

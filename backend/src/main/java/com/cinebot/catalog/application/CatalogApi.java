package com.cinebot.catalog.application;

import com.cinebot.catalog.api.GenreResponse;
import com.cinebot.catalog.api.MovieDetailResponse;
import com.cinebot.catalog.api.MovieSummaryResponse;
import com.cinebot.catalog.api.SnackResponse;
import com.cinebot.catalog.domain.CatalogLocales;
import com.cinebot.catalog.domain.CreditRole;
import com.cinebot.catalog.domain.SnackPrices;
import com.cinebot.catalog.infra.CatalogueRedisCache;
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
import com.cinebot.common.domain.AgeRating;
import com.cinebot.common.domain.MovieStatus;
import com.cinebot.common.error.ApiException;
import com.cinebot.common.error.ErrorCode;
import com.cinebot.membership.application.MembershipService;
import com.fasterxml.jackson.core.type.TypeReference;
import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Public catalogue reads. Redis holds locale payloads only; the VIP snack price is applied afterwards. */
@Service
public class CatalogApi {

    private static final TypeReference<List<MovieSummaryResponse>> SUMMARIES = new TypeReference<>() {
    };
    private static final TypeReference<List<SnackBase>> SNACKS = new TypeReference<>() {
    };

    private final MovieRepository movies;
    private final MovieTranslationRepository movieTranslations;
    private final GenreRepository genres;
    private final GenreTranslationRepository genreTranslations;
    private final MovieGenreRepository movieGenres;
    private final MovieCreditRepository credits;
    private final SnackRepository snacks;
    private final SnackTranslationRepository snackTranslations;
    private final CatalogueRedisCache cache;
    private final MembershipService membership;
    private final Clock clock;

    public CatalogApi(
            MovieRepository movies,
            MovieTranslationRepository movieTranslations,
            GenreRepository genres,
            GenreTranslationRepository genreTranslations,
            MovieGenreRepository movieGenres,
            MovieCreditRepository credits,
            SnackRepository snacks,
            SnackTranslationRepository snackTranslations,
            CatalogueRedisCache cache,
            MembershipService membership,
            Clock clock) {
        this.movies = movies;
        this.movieTranslations = movieTranslations;
        this.genres = genres;
        this.genreTranslations = genreTranslations;
        this.movieGenres = movieGenres;
        this.credits = credits;
        this.snacks = snacks;
        this.snackTranslations = snackTranslations;
        this.cache = cache;
        this.membership = membership;
        this.clock = clock;
    }

    public static String moviesKey(MovieStatus status, String genre, String tag) {
        return "cb:cat:movies:" + status.name() + ":" + (genre == null ? "-" : genre) + ":" + tag;
    }

    public static String detailKey(String slug, String tag) {
        return "cb:cat:movie:" + slug + ":" + tag;
    }

    public static String snacksKey(String tag) {
        return "cb:cat:snacks:" + tag;
    }

    @Transactional(readOnly = true)
    public List<MovieSummaryResponse> list(MovieStatus status, String genre, Locale locale) {
        if (status == null || status == MovieStatus.ENDED) {
            return List.of();
        }
        String code = genre == null || genre.isBlank() ? null : genre;
        String tag = CatalogLocales.tag(locale);
        String key = moviesKey(status, code, tag);
        Optional<List<MovieSummaryResponse>> cached = cache.read(key, SUMMARIES);
        if (cached.isPresent()) {
            return cached.get();
        }
        if (code != null && genres.findByCode(code).isEmpty()) {
            return List.of();
        }
        List<MovieSummaryResponse> loaded = new ArrayList<>();
        for (MovieDraft draft : loadMovies(status, code, tag)) {
            loaded.add(draft.summary());
        }
        List<MovieSummaryResponse> response = List.copyOf(loaded);
        cache.write(key, response);
        return response;
    }

    @Transactional(readOnly = true)
    public MovieDetailResponse detail(String slug, Locale locale) {
        String tag = CatalogLocales.tag(locale);
        String key = detailKey(slug, tag);
        Optional<MovieDetailResponse> cached = cache.read(key, MovieDetailResponse.class);
        if (cached.isPresent()) {
            return cached.get();
        }
        MovieEntity movie = movies.findBySlug(slug).orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND, null));
        if (movie.getStatus() == MovieStatus.ENDED) {
            throw new ApiException(ErrorCode.NOT_FOUND, null);
        }
        MovieDetailResponse response = drafts(List.of(movie), tag).get(0).detail();
        cache.write(key, response);
        return response;
    }

    @Transactional(readOnly = true)
    public List<SnackResponse> snacks(Long userId, Locale locale) {
        String tag = CatalogLocales.tag(locale);
        String key = snacksKey(tag);
        List<SnackBase> bases = cache.read(key, SNACKS).orElseGet(() -> {
            List<SnackBase> loaded = loadSnacks(tag);
            cache.write(key, loaded);
            return loaded;
        });
        int pct = membership.snackDiscountPct(userId, clock.instant());
        List<SnackResponse> response = new ArrayList<>(bases.size());
        for (SnackBase base : bases) {
            response.add(new SnackResponse(
                    base.id(),
                    base.code(),
                    base.name(),
                    base.description(),
                    base.imageUrl(),
                    base.combo(),
                    base.price(),
                    SnackPrices.discountedUnitPrice(base.price(), pct),
                    pct));
        }
        return List.copyOf(response);
    }

    private List<MovieDraft> loadMovies(MovieStatus status, String genre, String tag) {
        List<MovieEntity> found = new ArrayList<>(movies.findByStatus(status));
        if (genre != null) {
            Set<Long> ids = movieIdsForGenre(genre);
            found.removeIf(movie -> !ids.contains(movie.getId()));
        }
        Comparator<LocalDate> byDate = status == MovieStatus.COMING_SOON
                ? Comparator.nullsLast(Comparator.naturalOrder())
                : Comparator.nullsLast(Comparator.reverseOrder());
        found.sort(Comparator.comparing(MovieEntity::getReleaseDate, byDate).thenComparing(MovieEntity::getId));
        return drafts(found, tag);
    }

    private Set<Long> movieIdsForGenre(String code) {
        Optional<GenreEntity> genre = genres.findByCode(code);
        if (genre.isEmpty()) {
            return Set.of();
        }
        return new HashSet<>(movieGenres.findMovieIdsByGenreId(genre.get().getId()));
    }

    private List<MovieDraft> drafts(List<MovieEntity> found, String tag) {
        if (found.isEmpty()) {
            return List.of();
        }
        List<Long> ids = found.stream().map(MovieEntity::getId).toList();
        Map<Long, List<MovieTranslationEntity>> translations = new HashMap<>();
        for (MovieTranslationEntity row : movieTranslations.findByIdMovieIdIn(ids)) {
            translations.computeIfAbsent(row.getMovieId(), id -> new ArrayList<>()).add(row);
        }
        Map<Long, List<MovieCreditEntity>> creditRows = new HashMap<>();
        for (MovieCreditEntity row : credits.findByMovieIdIn(ids)) {
            creditRows.computeIfAbsent(row.getMovieId(), id -> new ArrayList<>()).add(row);
        }
        Map<Long, List<GenreResponse>> genreNames = genreNames(ids, tag);
        List<MovieDraft> drafts = new ArrayList<>(found.size());
        for (MovieEntity movie : found) {
            MovieTranslationEntity text = choose(translations.get(movie.getId()), tag);
            drafts.add(new MovieDraft(
                    movie.getId(),
                    movie.getSlug(),
                    text == null ? movie.getOriginalTitle() : text.getTitle(),
                    movie.getOriginalTitle(),
                    movie.getStatus(),
                    movie.getAgeRating(),
                    movie.getDurationMin(),
                    genreNames.getOrDefault(movie.getId(), List.of()),
                    movie.getCountryCode(),
                    movie.getAudioLanguage(),
                    movie.getSubtitleLanguage(),
                    movie.getReleaseDate(),
                    movie.getPosterUrl(),
                    movie.getBackdropUrl(),
                    movie.getTrailerYoutubeId(),
                    text == null || text.getSynopsis() == null ? "" : text.getSynopsis(),
                    names(creditRows.get(movie.getId()), CreditRole.DIRECTOR),
                    names(creditRows.get(movie.getId()), CreditRole.CAST)));
        }
        return drafts;
    }

    private Map<Long, List<GenreResponse>> genreNames(List<Long> movieIds, String tag) {
        List<MovieGenreEntity> links = movieGenres.findByIdMovieIdIn(movieIds);
        if (links.isEmpty()) {
            return Map.of();
        }
        Set<Long> genreIds = new HashSet<>();
        for (MovieGenreEntity link : links) {
            genreIds.add(link.getGenreId());
        }
        Map<Long, GenreEntity> byId = new HashMap<>();
        for (GenreEntity genre : genres.findAllById(genreIds)) {
            byId.put(genre.getId(), genre);
        }
        Map<Long, List<GenreTranslationEntity>> translations = new HashMap<>();
        for (GenreTranslationEntity row : genreTranslations.findByIdGenreIdIn(genreIds)) {
            translations.computeIfAbsent(row.getGenreId(), id -> new ArrayList<>()).add(row);
        }
        Map<Long, List<MovieGenreEntity>> byMovie = new HashMap<>();
        for (MovieGenreEntity link : links) {
            byMovie.computeIfAbsent(link.getMovieId(), id -> new ArrayList<>()).add(link);
        }
        Map<Long, List<GenreResponse>> result = new HashMap<>();
        for (Map.Entry<Long, List<MovieGenreEntity>> entry : byMovie.entrySet()) {
            List<MovieGenreEntity> ordered = new ArrayList<>(entry.getValue());
            ordered.sort(Comparator.comparingInt(MovieGenreEntity::getSortOrder).thenComparingLong(MovieGenreEntity::getGenreId));
            List<GenreResponse> names = new ArrayList<>(ordered.size());
            for (MovieGenreEntity link : ordered) {
                GenreEntity genre = byId.get(link.getGenreId());
                if (genre == null) {
                    continue;
                }
                GenreTranslationEntity text = chooseGenre(translations.get(link.getGenreId()), tag);
                names.add(new GenreResponse(genre.getCode(), text == null ? genre.getCode() : text.getName()));
            }
            result.put(entry.getKey(), List.copyOf(names));
        }
        return result;
    }

    private List<SnackBase> loadSnacks(String tag) {
        List<SnackEntity> rows = snacks.findByActiveTrueOrderBySortOrderAscIdAsc();
        if (rows.isEmpty()) {
            return List.of();
        }
        List<Long> ids = rows.stream().map(SnackEntity::getId).toList();
        Map<Long, List<SnackTranslationEntity>> translations = new HashMap<>();
        for (SnackTranslationEntity row : snackTranslations.findByIdSnackIdIn(ids)) {
            translations.computeIfAbsent(row.getSnackId(), id -> new ArrayList<>()).add(row);
        }
        List<SnackBase> bases = new ArrayList<>(rows.size());
        for (SnackEntity snack : rows) {
            SnackTranslationEntity text = chooseSnack(translations.get(snack.getId()), tag);
            bases.add(new SnackBase(
                    snack.getId(),
                    snack.getCode(),
                    text == null ? snack.getCode() : text.getName(),
                    text == null ? null : text.getDescription(),
                    snack.getImageUrl(),
                    snack.isCombo(),
                    snack.getPrice()));
        }
        return List.copyOf(bases);
    }

    private static List<String> names(List<MovieCreditEntity> rows, CreditRole role) {
        if (rows == null || rows.isEmpty()) {
            return List.of();
        }
        List<MovieCreditEntity> matching = new ArrayList<>();
        for (MovieCreditEntity row : rows) {
            if (row.getRole() == role) {
                matching.add(row);
            }
        }
        matching.sort(Comparator.comparingInt(MovieCreditEntity::getSortOrder).thenComparing(MovieCreditEntity::getPersonName));
        List<String> names = new ArrayList<>(matching.size());
        for (MovieCreditEntity row : matching) {
            names.add(row.getPersonName());
        }
        return List.copyOf(names);
    }

    private static MovieTranslationEntity choose(List<MovieTranslationEntity> rows, String tag) {
        if (rows == null) {
            return null;
        }
        MovieTranslationEntity vietnamese = null;
        MovieTranslationEntity match = null;
        for (MovieTranslationEntity row : rows) {
            if (CatalogLocales.VI.equals(row.getLocale())) {
                vietnamese = row;
            }
            if (tag.equals(row.getLocale())) {
                match = row;
            }
        }
        return match != null ? match : vietnamese;
    }

    private static GenreTranslationEntity chooseGenre(List<GenreTranslationEntity> rows, String tag) {
        if (rows == null) {
            return null;
        }
        GenreTranslationEntity vietnamese = null;
        GenreTranslationEntity match = null;
        for (GenreTranslationEntity row : rows) {
            if (CatalogLocales.VI.equals(row.getLocale())) {
                vietnamese = row;
            }
            if (tag.equals(row.getLocale())) {
                match = row;
            }
        }
        return match != null ? match : vietnamese;
    }

    private static SnackTranslationEntity chooseSnack(List<SnackTranslationEntity> rows, String tag) {
        if (rows == null) {
            return null;
        }
        SnackTranslationEntity vietnamese = null;
        SnackTranslationEntity match = null;
        for (SnackTranslationEntity row : rows) {
            if (CatalogLocales.VI.equals(row.getLocale())) {
                vietnamese = row;
            }
            if (tag.equals(row.getLocale())) {
                match = row;
            }
        }
        return match != null ? match : vietnamese;
    }

    private record MovieDraft(
            long id,
            String slug,
            String title,
            String originalTitle,
            MovieStatus status,
            AgeRating ageRating,
            int durationMin,
            List<GenreResponse> genres,
            String countryCode,
            String audioLanguage,
            String subtitleLanguage,
            LocalDate releaseDate,
            String posterUrl,
            String backdropUrl,
            String trailerYoutubeId,
            String synopsis,
            List<String> directors,
            List<String> cast) {

        private MovieSummaryResponse summary() {
            return new MovieSummaryResponse(
                    id, slug, title, originalTitle, status, ageRating, durationMin, genres, countryCode, audioLanguage,
                    subtitleLanguage, releaseDate, posterUrl, backdropUrl, trailerYoutubeId, synopsis, directors);
        }

        private MovieDetailResponse detail() {
            return new MovieDetailResponse(
                    id, slug, title, originalTitle, status, ageRating, durationMin, genres, countryCode, audioLanguage,
                    subtitleLanguage, releaseDate, posterUrl, backdropUrl, trailerYoutubeId, synopsis, directors, cast);
        }
    }
}

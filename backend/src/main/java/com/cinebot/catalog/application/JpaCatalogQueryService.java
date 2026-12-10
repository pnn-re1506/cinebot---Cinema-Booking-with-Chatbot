package com.cinebot.catalog.application;

import com.cinebot.catalog.domain.CatalogLocales;
import com.cinebot.catalog.infra.MovieEntity;
import com.cinebot.catalog.infra.MovieRepository;
import com.cinebot.catalog.infra.MovieTranslationEntity;
import com.cinebot.catalog.infra.MovieTranslationRepository;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class JpaCatalogQueryService implements CatalogQueryService {

    private final MovieRepository movies;
    private final MovieTranslationRepository translations;

    public JpaCatalogQueryService(MovieRepository movies, MovieTranslationRepository translations) {
        this.movies = movies;
        this.translations = translations;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<MovieSchedulingInfo> findMovie(long movieId) {
        return movies.findById(movieId).map(JpaCatalogQueryService::scheduling);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<MovieSchedulingInfo> findMovieBySlug(String slug) {
        if (slug == null || slug.isBlank()) {
            return Optional.empty();
        }
        return movies.findBySlug(slug).map(JpaCatalogQueryService::scheduling);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<MovieDisplayInfo> findMovieDisplay(long movieId, Locale locale) {
        return movies.findById(movieId).map(movie -> new MovieDisplayInfo(
                movie.getId(),
                movie.getSlug(),
                title(movie, CatalogLocales.tag(locale)),
                movie.getAgeRating(),
                movie.getDurationMin(),
                movie.getPosterUrl(),
                movie.getBackdropUrl()));
    }

    private String title(MovieEntity movie, String tag) {
        List<MovieTranslationEntity> rows = translations.findByIdMovieId(movie.getId());
        String chosen = null;
        String vietnamese = null;
        for (MovieTranslationEntity row : rows) {
            if (CatalogLocales.VI.equals(row.getLocale())) {
                vietnamese = row.getTitle();
            }
            if (tag.equals(row.getLocale())) {
                chosen = row.getTitle();
            }
        }
        if (chosen != null) {
            return chosen;
        }
        if (vietnamese != null) {
            return vietnamese;
        }
        return movie.getOriginalTitle();
    }

    private static MovieSchedulingInfo scheduling(MovieEntity movie) {
        return new MovieSchedulingInfo(
                movie.getId(),
                movie.getSlug(),
                movie.getDurationMin(),
                movie.getStatus(),
                movie.getAgeRating());
    }
}

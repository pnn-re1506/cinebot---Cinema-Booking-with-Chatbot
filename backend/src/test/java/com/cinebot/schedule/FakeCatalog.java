package com.cinebot.schedule;

import com.cinebot.catalog.application.CatalogQueryService;
import com.cinebot.catalog.application.MovieDisplayInfo;
import com.cinebot.catalog.application.MovieSchedulingInfo;
import com.cinebot.common.domain.AgeRating;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/** Stand-in for the catalogue port (task B2). */
public final class FakeCatalog implements CatalogQueryService {

    private final Map<Long, MovieSchedulingInfo> byId = new ConcurrentHashMap<>();
    private final Map<String, Long> bySlug = new ConcurrentHashMap<>();
    private final Map<Long, MovieDisplayInfo> vietnamese = new ConcurrentHashMap<>();
    private final Map<Long, MovieDisplayInfo> english = new ConcurrentHashMap<>();

    public void clear() {
        byId.clear();
        bySlug.clear();
        vietnamese.clear();
        english.clear();
    }

    public void add(MovieSchedulingInfo info, String viTitle, String enTitle, String posterUrl, String backdropUrl) {
        byId.put(info.id(), info);
        bySlug.put(info.slug(), info.id());
        vietnamese.put(info.id(), display(info, viTitle, posterUrl, backdropUrl));
        english.put(info.id(), display(info, enTitle, posterUrl, backdropUrl));
    }

    @Override
    public Optional<MovieSchedulingInfo> findMovie(long movieId) {
        return Optional.ofNullable(byId.get(movieId));
    }

    @Override
    public Optional<MovieSchedulingInfo> findMovieBySlug(String slug) {
        Long id = bySlug.get(slug);
        return id == null ? Optional.empty() : findMovie(id);
    }

    @Override
    public Optional<MovieDisplayInfo> findMovieDisplay(long movieId, Locale locale) {
        if (locale != null && "en".equalsIgnoreCase(locale.getLanguage()) && english.containsKey(movieId)) {
            return Optional.of(english.get(movieId));
        }
        return Optional.ofNullable(vietnamese.get(movieId));
    }

    private static MovieDisplayInfo display(
            MovieSchedulingInfo info, String title, String posterUrl, String backdropUrl) {
        return new MovieDisplayInfo(
                info.id(), info.slug(), title, info.ageRating() == null ? AgeRating.T13 : info.ageRating(),
                info.durationMin(), posterUrl, backdropUrl);
    }
}

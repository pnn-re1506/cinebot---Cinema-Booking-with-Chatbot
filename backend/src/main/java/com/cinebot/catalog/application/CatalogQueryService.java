package com.cinebot.catalog.application;

import java.util.Locale;
import java.util.Optional;

/** Read-only catalogue facts for other modules (ER-02). Implemented by task B2. */
public interface CatalogQueryService {

    /**
     * Movie used when generating or validating a showtime (BR-22, BR-23).
     *
     * @return empty when the movie does not exist
     */
    Optional<MovieSchedulingInfo> findMovie(long movieId);

    /**
     * Same facts as {@link #findMovie(long)}, looked up by the public slug ({@code GET /api/movies/{slug}/showtimes}).
     *
     * @return empty when no movie has this slug
     */
    Optional<MovieSchedulingInfo> findMovieBySlug(String slug);

    /**
     * Display facts for the contract's {@code MovieRef} (e.g. {@code ShowtimeDetail.movie}). The title is in
     * {@code locale}, falling back to Vietnamese.
     *
     * @return empty when the movie does not exist
     */
    Optional<MovieDisplayInfo> findMovieDisplay(long movieId, Locale locale);
}

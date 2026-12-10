package com.cinebot.catalog.api;

import com.cinebot.common.domain.AgeRating;
import com.cinebot.common.domain.MovieStatus;
import java.time.LocalDate;
import java.util.List;

public record MovieDetailResponse(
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
}

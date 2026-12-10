package com.cinebot.catalog.application;

import com.cinebot.common.domain.AgeRating;
import com.cinebot.common.domain.MovieStatus;
import java.time.LocalDate;
import java.util.List;

public record MovieSeed(
        String slug,
        String originalTitle,
        int durationMin,
        AgeRating ageRating,
        List<String> genres,
        List<String> directors,
        List<String> cast,
        String trailerYoutubeId,
        String poster,
        String backdrop,
        MovieStatus status,
        LocalDate releaseDate,
        Integer releaseOffsetDays,
        String countryCode,
        String audioLanguage,
        String subtitleLanguage,
        LocalizedText titles,
        LocalizedText synopses) {
}

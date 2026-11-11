package com.cinebot.schedule.api;

import com.cinebot.common.domain.AgeRating;

public record MovieRef(
        long id,
        String slug,
        String title,
        AgeRating ageRating,
        int durationMin,
        String posterUrl,
        String backdropUrl) {
}

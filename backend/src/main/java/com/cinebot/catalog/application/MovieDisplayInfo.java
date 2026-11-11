package com.cinebot.catalog.application;

import com.cinebot.common.domain.AgeRating;

/** Movie facts behind the contract's {@code MovieRef}; {@code title} is already localised. */
public record MovieDisplayInfo(
        long id,
        String slug,
        String title,
        AgeRating ageRating,
        int durationMin,
        String posterUrl,
        String backdropUrl) {
}

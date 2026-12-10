package com.cinebot.catalog.api;

import com.fasterxml.jackson.annotation.JsonProperty;

public record SnackResponse(
        long id,
        String code,
        String name,
        String description,
        String imageUrl,
        @JsonProperty("isCombo") boolean isCombo,
        long price,
        long discountedPrice,
        int discountPct) {

    @Override
    @JsonProperty("isCombo")
    public boolean isCombo() {
        return isCombo;
    }
}

package com.cinebot.pricing.domain;

import java.util.Objects;

/** A snack line before the VIP discount. Quantity limits are checked by {@link SnackDiscount} (BR-19a). */
public record SnackLine(String code, long unitPrice, int quantity) {

    public SnackLine {
        Objects.requireNonNull(code, "code");
        if (code.isBlank()) {
            throw new IllegalArgumentException("code");
        }
        if (unitPrice < 0) {
            throw new IllegalArgumentException("unitPrice");
        }
    }
}

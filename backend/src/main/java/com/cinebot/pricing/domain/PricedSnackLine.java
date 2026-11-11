package com.cinebot.pricing.domain;

import java.util.Objects;

/** One snack line after rounding (BR-19). {@code lineTotal} is the discounted unit price times quantity. */
public record PricedSnackLine(String code, int discountPct, long discountedUnitPrice, long lineTotal) {

    public PricedSnackLine {
        Objects.requireNonNull(code, "code");
    }
}

package com.cinebot.pricing.domain;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * VIP snack rounding (BR-19) and the pure quantity limits (BR-19a).
 *
 * <p>The discounted unit price is {@code (unitPrice * (100 - pct) / 100_000) * 1_000}, which rounds down to 1,000 VND.
 * Each line quantity must be 1–10 and a basket has at most 20 lines. Whether a snack is active is a catalogue fact,
 * not a function of price and quantity.
 */
public final class SnackDiscount {

    public static final int MIN_QUANTITY = 1;
    public static final int MAX_QUANTITY = 10;
    public static final int MAX_LINES = 20;
    public static final int ROUND_TO = 1_000;

    private SnackDiscount() {
    }

    public static long discountedUnitPrice(long unitPrice, int discountPct) {
        if (unitPrice < 0) {
            throw new IllegalArgumentException("unitPrice");
        }
        if (discountPct < 0 || discountPct > 100) {
            throw new IllegalArgumentException("discountPct");
        }
        long kept = Math.multiplyExact(unitPrice, 100L - discountPct);
        return (kept / 100_000L) * ROUND_TO;
    }

    public static Optional<SnackLimitViolation> checkLines(List<SnackLine> lines) {
        Objects.requireNonNull(lines, "lines");
        if (lines.size() > MAX_LINES) {
            return Optional.of(SnackLimitViolation.TOO_MANY_LINES);
        }
        for (SnackLine line : lines) {
            if (line.quantity() < MIN_QUANTITY || line.quantity() > MAX_QUANTITY) {
                return Optional.of(SnackLimitViolation.QUANTITY_OUT_OF_RANGE);
            }
        }
        return Optional.empty();
    }

    public static PricedSnackLine price(SnackLine line, int discountPct) {
        Objects.requireNonNull(line, "line");
        if (line.quantity() < MIN_QUANTITY || line.quantity() > MAX_QUANTITY) {
            throw new IllegalArgumentException(SnackLimitViolation.QUANTITY_OUT_OF_RANGE.name());
        }
        long discounted = discountedUnitPrice(line.unitPrice(), discountPct);
        long lineTotal = Math.multiplyExact(discounted, line.quantity());
        return new PricedSnackLine(line.code(), discountPct, discounted, lineTotal);
    }
}

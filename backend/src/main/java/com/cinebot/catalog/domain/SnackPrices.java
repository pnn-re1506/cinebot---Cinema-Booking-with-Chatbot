package com.cinebot.catalog.domain;

/**
 * VIP snack unit price (BR-19): {@code floor(price × (100 − pct) / 100 / 1000) × 1000}.
 * Same integer form as {@code pricing.domain.SnackDiscount}.
 */
public final class SnackPrices {

    private SnackPrices() {
    }

    public static long discountedUnitPrice(long price, int discountPct) {
        if (price < 0) {
            throw new IllegalArgumentException("price");
        }
        if (discountPct < 0 || discountPct > 100) {
            throw new IllegalArgumentException("discountPct");
        }
        long kept = Math.multiplyExact(price, 100L - discountPct);
        return (kept / 100_000L) * 1_000L;
    }
}

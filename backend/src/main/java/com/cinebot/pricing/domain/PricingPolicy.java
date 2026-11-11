package com.cinebot.pricing.domain;

import java.time.DayOfWeek;
import java.time.Instant;
import java.util.Objects;

/** One pricing-policy version. Money is VND. {@code id} is null only for an unsaved calculation. */
public record PricingPolicy(
        Long id,
        Instant effectiveFrom,
        DayOfWeek discountDay,
        long adultDiscountDay,
        long adultWeekday,
        long adultWeekend,
        long studentPrice,
        long coupleSurcharge,
        int pointsRatePct,
        long vipThresholdPoints,
        int vipSnackDiscountPct,
        int holdMinutes) {

    public PricingPolicy {
        Objects.requireNonNull(effectiveFrom, "effectiveFrom");
        Objects.requireNonNull(discountDay, "discountDay");
        DiscountDay.code(discountDay);
        if (adultDiscountDay < 0 || adultWeekday < 0 || adultWeekend < 0 || studentPrice < 0 || coupleSurcharge < 0) {
            throw new IllegalArgumentException("price");
        }
        if (pointsRatePct < 0 || pointsRatePct > 100) {
            throw new IllegalArgumentException("pointsRatePct");
        }
        if (vipThresholdPoints < 0) {
            throw new IllegalArgumentException("vipThresholdPoints");
        }
        if (vipSnackDiscountPct < 0 || vipSnackDiscountPct > 100) {
            throw new IllegalArgumentException("vipSnackDiscountPct");
        }
        if (holdMinutes <= 0) {
            throw new IllegalArgumentException("holdMinutes");
        }
    }
}

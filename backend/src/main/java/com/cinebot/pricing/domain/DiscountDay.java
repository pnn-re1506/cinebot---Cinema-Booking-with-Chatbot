package com.cinebot.pricing.domain;

import java.time.DayOfWeek;

/** Discount day codes stored on {@code pricing_policies.discount_day_of_week} (BR-02). Monday–Friday only. */
public final class DiscountDay {

    private DiscountDay() {
    }

    public static DayOfWeek parse(String code) {
        return switch (code) {
            case "MON" -> DayOfWeek.MONDAY;
            case "TUE" -> DayOfWeek.TUESDAY;
            case "WED" -> DayOfWeek.WEDNESDAY;
            case "THU" -> DayOfWeek.THURSDAY;
            case "FRI" -> DayOfWeek.FRIDAY;
            default -> throw new IllegalArgumentException("discount day must be Monday-Friday");
        };
    }

    public static String code(DayOfWeek day) {
        return switch (day) {
            case MONDAY -> "MON";
            case TUESDAY -> "TUE";
            case WEDNESDAY -> "WED";
            case THURSDAY -> "THU";
            case FRIDAY -> "FRI";
            case SATURDAY, SUNDAY -> throw new IllegalArgumentException("discount day must be Monday-Friday");
        };
    }
}

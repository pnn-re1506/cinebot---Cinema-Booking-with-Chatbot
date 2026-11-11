package com.cinebot.pricing.domain;

import com.cinebot.support.SharedFixtures;
import com.fasterxml.jackson.databind.JsonNode;
import java.io.IOException;
import java.time.Instant;
import java.time.OffsetDateTime;

final class PricingCases {

    private static final JsonNode ROOT;

    static {
        try {
            ROOT = SharedFixtures.readTree("pricing-cases.json");
        } catch (IOException exception) {
            throw new ExceptionInInitializerError(exception);
        }
    }

    private PricingCases() {
    }

    static JsonNode root() {
        return ROOT;
    }

    static Instant instant(String text) {
        return OffsetDateTime.parse(text).toInstant();
    }

    static PricingPolicy policy(JsonNode override) {
        JsonNode defaults = ROOT.get("defaultPolicy");
        return new PricingPolicy(
                null,
                Instant.EPOCH,
                DiscountDay.parse(text(override, defaults, "discountDayOfWeek")),
                number(override, defaults, "adultDiscountDay"),
                number(override, defaults, "adultWeekday"),
                number(override, defaults, "adultWeekend"),
                number(override, defaults, "studentPrice"),
                number(override, defaults, "coupleSurcharge"),
                (int) number(override, defaults, "pointsRatePct"),
                number(override, defaults, "vipThresholdPoints"),
                (int) number(override, defaults, "vipSnackDiscountPct"),
                (int) number(override, defaults, "holdMinutes"));
    }

    private static String text(JsonNode override, JsonNode defaults, String name) {
        if (override != null && !override.isNull() && override.has(name)) {
            return override.get(name).asText();
        }
        return defaults.get(name).asText();
    }

    private static long number(JsonNode override, JsonNode defaults, String name) {
        if (override != null && !override.isNull() && override.has(name)) {
            return override.get(name).asLong();
        }
        return defaults.get(name).asLong();
    }
}

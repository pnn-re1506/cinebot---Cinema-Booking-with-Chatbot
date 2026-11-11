package com.cinebot.schedule;

import com.cinebot.common.domain.DayType;
import com.cinebot.common.time.CinemaTime;
import com.cinebot.pricing.application.PriceQuote;
import com.cinebot.pricing.application.PricingService;
import java.time.DayOfWeek;
import java.time.Instant;

/**
 * Stand-in for pricing (task B1). Day type follows BR-02 with Tuesday as the discount day, which is the seeded policy.
 */
public final class FakePricing implements PricingService {

    @Override
    public PriceQuote quote(Instant startsAt) {
        DayOfWeek day = startsAt.atZone(CinemaTime.ZONE).getDayOfWeek();
        DayType dayType = switch (day) {
            case TUESDAY -> DayType.DISCOUNT_DAY;
            case SATURDAY, SUNDAY -> DayType.WEEKEND;
            default -> DayType.WEEKDAY;
        };
        long adult = switch (dayType) {
            case DISCOUNT_DAY -> 45_000L;
            case WEEKDAY -> 55_000L;
            case WEEKEND -> 65_000L;
        };
        return new PriceQuote(1L, dayType, adult, 45_000L, adult * 2 + 10_000L, 10, 5, 50_000L, 15);
    }
}

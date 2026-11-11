package com.cinebot.pricing.domain;

import com.cinebot.common.domain.DayType;
import com.cinebot.common.time.CinemaTime;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.ZoneId;
import java.util.Objects;

/** Day type from the showtime's local start date in the cinema timezone (BR-02). */
public final class DayTypeResolver {

    private final ZoneId zone;

    public DayTypeResolver() {
        this(CinemaTime.ZONE);
    }

    public DayTypeResolver(ZoneId zone) {
        this.zone = Objects.requireNonNull(zone, "zone");
    }

    public DayType resolve(Instant startsAt, DayOfWeek discountDay) {
        Objects.requireNonNull(startsAt, "startsAt");
        Objects.requireNonNull(discountDay, "discountDay");
        DiscountDay.code(discountDay);
        DayOfWeek localDay = startsAt.atZone(zone).getDayOfWeek();
        if (localDay == discountDay) {
            return DayType.DISCOUNT_DAY;
        }
        if (localDay == DayOfWeek.SATURDAY || localDay == DayOfWeek.SUNDAY) {
            return DayType.WEEKEND;
        }
        return DayType.WEEKDAY;
    }
}

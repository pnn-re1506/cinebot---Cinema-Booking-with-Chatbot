package com.cinebot.user.domain;

import java.time.Instant;
import java.time.ZoneId;

/**
 * VIP window on {@code users.vip_since} / {@code users.vip_until} (BR-18, ARCHITECTURE §5.2).
 * {@code vip_since} is the current period start and is null after a lapse. {@code vip_until} is kept as history.
 * The expiry instant is not part of the active period.
 */
public final class VipMembership {

    private VipMembership() {
    }

    public static boolean isVip(Instant vipSince, Instant vipUntil, Instant now) {
        if (vipSince == null || vipUntil == null || now == null) {
            return false;
        }
        return !now.isBefore(vipSince) && now.isBefore(vipUntil);
    }

    /** Same local date and time one year later. 29 February resolves to 28 February (BR-18). */
    public static Instant plusTwelveMonths(Instant start, ZoneId zone) {
        return start.atZone(zone).plusYears(1).toInstant();
    }
}

package com.cinebot.membership.domain;

import com.cinebot.common.time.CinemaTime;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Points, qualifying balance and VIP transitions (BR-16, BR-17, BR-18). Pure functions: pass instants from an
 * injected {@code Clock}. Periods use the cinema zone; 29 February moves to 28 February. The expiry instant is
 * excluded. {@link #isVip} is {@code vipUntil != null && at < vipUntil} and does not read {@code vipSince}.
 */
public final class MembershipPolicy {

    private final int pointsRatePct;
    private final long vipThresholdPoints;
    private final int validityYears;

    public MembershipPolicy(int pointsRatePct, long vipThresholdPoints, int validityYears) {
        if (pointsRatePct < 0 || pointsRatePct > 100) {
            throw new IllegalArgumentException("pointsRatePct");
        }
        if (vipThresholdPoints < 0) {
            throw new IllegalArgumentException("vipThresholdPoints");
        }
        if (validityYears < 1) {
            throw new IllegalArgumentException("validityYears");
        }
        this.pointsRatePct = pointsRatePct;
        this.vipThresholdPoints = vipThresholdPoints;
        this.validityYears = validityYears;
    }

    public long pointsForTickets(long ticketSubtotal) {
        if (ticketSubtotal < 0) {
            throw new IllegalArgumentException("ticketSubtotal");
        }
        return Math.multiplyExact(ticketSubtotal, pointsRatePct) / 100L;
    }

    public Instant plusValidity(Instant instant) {
        Objects.requireNonNull(instant, "instant");
        return instant.atZone(CinemaTime.ZONE).plusYears(validityYears).toInstant();
    }

    public long qualifyingPoints(List<LedgerEntry> ledger, Instant at) {
        Objects.requireNonNull(ledger, "ledger");
        Objects.requireNonNull(at, "at");
        long sum = 0;
        for (LedgerEntry entry : ledger) {
            if (!entry.earnedAt().isAfter(at) && at.isBefore(entry.expiresAt())) {
                sum += entry.points();
            }
        }
        return sum;
    }

    public boolean isVip(Instant vipUntil, Instant at) {
        Objects.requireNonNull(at, "at");
        return vipUntil != null && at.isBefore(vipUntil);
    }

    public MembershipOutcome inspect(List<LedgerEntry> ledger, Instant vipSince, Instant vipUntil, Instant at) {
        return outcome(ledger, vipSince, vipUntil, at, null, null, null);
    }

    public MembershipOutcome confirm(
            List<LedgerEntry> ledger,
            Instant vipSince,
            Instant vipUntil,
            Instant at,
            boolean memberBooking,
            long ticketSubtotal,
            String bookingRef) {
        Objects.requireNonNull(at, "at");
        List<LedgerEntry> updated = new ArrayList<>(ledger);
        LedgerEntry created = null;
        Long pointsEarned = null;
        if (memberBooking) {
            long points = pointsForTickets(ticketSubtotal);
            pointsEarned = points;
            created = new LedgerEntry(bookingRef, LedgerType.EARN, points, at, plusValidity(at));
            updated.add(created);
        }
        Instant since = vipSince;
        Instant until = vipUntil;
        VipEvent event = null;
        long qualifying = qualifyingPoints(updated, at);
        if (memberBooking && !isVip(vipUntil, at) && qualifying >= vipThresholdPoints) {
            since = at;
            until = plusValidity(at);
            event = VipEvent.VIP_GRANTED;
        }
        return outcome(updated, since, until, at, event, created, pointsEarned);
    }

    public MembershipOutcome refund(
            List<LedgerEntry> ledger, Instant vipSince, Instant vipUntil, Instant at, String bookingRef) {
        Objects.requireNonNull(at, "at");
        LedgerEntry earn = openEarn(ledger, bookingRef);
        List<LedgerEntry> updated = new ArrayList<>(ledger);
        LedgerEntry reversal = new LedgerEntry(
                bookingRef, LedgerType.REVERSAL, -earn.points(), at, earn.expiresAt());
        updated.add(reversal);
        return outcome(updated, vipSince, vipUntil, at, null, reversal, null);
    }

    public MembershipOutcome evaluate(List<LedgerEntry> ledger, Instant vipSince, Instant vipUntil, Instant at) {
        Objects.requireNonNull(at, "at");
        if (vipSince != null && vipUntil == null) {
            throw new IllegalArgumentException("vipSince without vipUntil");
        }
        if (vipSince == null || at.isBefore(vipUntil)) {
            return outcome(ledger, vipSince, vipUntil, at, null, null, null);
        }
        Instant since = vipSince;
        Instant until = vipUntil;
        VipEvent event;
        if (qualifyingPoints(ledger, at) >= vipThresholdPoints) {
            until = plusValidity(vipUntil);
            event = VipEvent.VIP_RENEWED;
        } else {
            since = null;
            event = VipEvent.VIP_LAPSED;
        }
        return outcome(ledger, since, until, at, event, null, null);
    }

    private MembershipOutcome outcome(
            List<LedgerEntry> ledger,
            Instant vipSince,
            Instant vipUntil,
            Instant at,
            VipEvent event,
            LedgerEntry ledgerEntry,
            Long pointsEarned) {
        return new MembershipOutcome(
                ledger,
                vipSince,
                vipUntil,
                qualifyingPoints(ledger, at),
                isVip(vipUntil, at),
                event,
                ledgerEntry,
                pointsEarned);
    }

    private static LedgerEntry openEarn(List<LedgerEntry> ledger, String bookingRef) {
        Objects.requireNonNull(bookingRef, "bookingRef");
        LedgerEntry earn = null;
        boolean reversed = false;
        for (LedgerEntry entry : ledger) {
            if (!bookingRef.equals(entry.bookingRef())) {
                continue;
            }
            if (entry.type() == LedgerType.EARN) {
                earn = entry;
            } else if (entry.type() == LedgerType.REVERSAL) {
                reversed = true;
            }
        }
        if (earn == null || reversed) {
            throw new IllegalArgumentException("NO_OPEN_EARN");
        }
        return earn;
    }
}

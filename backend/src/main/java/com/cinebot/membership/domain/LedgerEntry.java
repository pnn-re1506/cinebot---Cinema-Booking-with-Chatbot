package com.cinebot.membership.domain;

import java.time.Instant;
import java.util.Objects;

/**
 * One ledger entry. {@code bookingRef} identifies the booking for an earn or its reversal.
 * A reversal may expire before {@code earnedAt} when the refund happens after the original expiry.
 */
public record LedgerEntry(
        String bookingRef, LedgerType type, long points, Instant earnedAt, Instant expiresAt) {

    public LedgerEntry {
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(earnedAt, "earnedAt");
        Objects.requireNonNull(expiresAt, "expiresAt");
        if (type != LedgerType.ADJUST && (bookingRef == null || bookingRef.isBlank())) {
            throw new IllegalArgumentException("bookingRef");
        }
        if (type == LedgerType.EARN && points < 0) {
            throw new IllegalArgumentException("earn points");
        }
        if (type == LedgerType.REVERSAL && points > 0) {
            throw new IllegalArgumentException("reversal points");
        }
    }
}

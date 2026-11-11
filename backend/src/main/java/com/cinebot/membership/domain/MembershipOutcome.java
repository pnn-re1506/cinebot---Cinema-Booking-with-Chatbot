package com.cinebot.membership.domain;

import java.time.Instant;
import java.util.List;

/**
 * Membership after one action. {@code event}, {@code ledgerEntry} and {@code pointsEarned} are null when that action
 * did not produce them. {@code vipSince} is null after a lapse; {@code vipUntil} is kept as history.
 */
public record MembershipOutcome(
        List<LedgerEntry> ledger,
        Instant vipSince,
        Instant vipUntil,
        long qualifyingPoints,
        boolean vip,
        VipEvent event,
        LedgerEntry ledgerEntry,
        Long pointsEarned) {

    public MembershipOutcome {
        ledger = List.copyOf(ledger);
    }
}

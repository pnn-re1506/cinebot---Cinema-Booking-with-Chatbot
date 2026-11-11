package com.cinebot.membership.domain;

/** Point-ledger entry kind. Matches {@code point_ledger.type}. */
public enum LedgerType {
    EARN,
    REVERSAL,
    ADJUST
}

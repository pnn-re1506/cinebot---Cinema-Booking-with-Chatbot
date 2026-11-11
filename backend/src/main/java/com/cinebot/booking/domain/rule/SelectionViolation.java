package com.cinebot.booking.domain.rule;

/** Why a selection fails the pure size and ticket-count checks (BR-05, BR-07). */
public enum SelectionViolation {
    NO_SEATS,
    TOO_MANY_UNITS,
    TICKET_COUNT_MISMATCH
}

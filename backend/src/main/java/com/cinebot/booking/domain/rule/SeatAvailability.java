package com.cinebot.booking.domain.rule;

/** Showtime seat state before the candidate selection is applied (BR-07, BR-08). */
public enum SeatAvailability {
    AVAILABLE,
    SOLD,
    HELD_BY_OTHER,
    BLOCKED;

    public boolean unavailable() {
        return this != AVAILABLE;
    }
}

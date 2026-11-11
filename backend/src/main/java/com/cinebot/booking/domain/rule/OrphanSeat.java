package com.cinebot.booking.domain.rule;

import java.util.Objects;

/** An orphan seat created by the selection, for highlighting and {@code ORPHAN_SEAT} (BR-08). */
public record OrphanSeat(String row, int seat, long seatId) {

    public OrphanSeat {
        Objects.requireNonNull(row, "row");
    }
}

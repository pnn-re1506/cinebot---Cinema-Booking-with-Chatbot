package com.cinebot.booking.domain.rule;

import java.util.Objects;

/** One physical seat in left-to-right row order. Neighbours are adjacent list positions (BR-08). */
public record RowSeat(long seatId, int seatNumber, SeatAvailability availability) {

    public RowSeat {
        Objects.requireNonNull(availability, "availability");
    }
}

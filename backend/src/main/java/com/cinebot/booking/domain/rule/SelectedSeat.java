package com.cinebot.booking.domain.rule;

import com.cinebot.common.domain.SeatType;
import java.util.Objects;

/** A seat the customer wants to book. A couple seat is one unit and admits two people (BR-01, BR-05). */
public record SelectedSeat(long seatId, String rowLabel, int seatNumber, SeatType seatType) {

    public SelectedSeat {
        Objects.requireNonNull(rowLabel, "rowLabel");
        Objects.requireNonNull(seatType, "seatType");
        if (rowLabel.isBlank()) {
            throw new IllegalArgumentException("rowLabel");
        }
    }
}

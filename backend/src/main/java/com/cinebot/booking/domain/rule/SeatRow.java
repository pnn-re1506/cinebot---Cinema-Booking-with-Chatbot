package com.cinebot.booking.domain.rule;

import com.cinebot.common.domain.SeatType;
import java.util.List;
import java.util.Objects;

/** A room row. Seats are left to right; a row is entirely one seat type (BR-07). */
public record SeatRow(String label, SeatType type, List<RowSeat> seats) {

    public SeatRow {
        Objects.requireNonNull(label, "label");
        Objects.requireNonNull(type, "type");
        if (label.isBlank()) {
            throw new IllegalArgumentException("label");
        }
        seats = List.copyOf(Objects.requireNonNull(seats, "seats"));
    }
}

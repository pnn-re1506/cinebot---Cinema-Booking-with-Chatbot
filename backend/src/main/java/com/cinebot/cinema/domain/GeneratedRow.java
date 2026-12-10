package com.cinebot.cinema.domain;

import com.cinebot.common.domain.SeatType;
import java.util.List;

/** One row, front to back, entirely one seat type (BR-07). */
public record GeneratedRow(String label, SeatType seatType, List<GeneratedSeat> seats) {

    public GeneratedRow {
        seats = List.copyOf(seats);
    }
}

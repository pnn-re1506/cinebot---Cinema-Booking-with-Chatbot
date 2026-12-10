package com.cinebot.cinema.domain;

import com.cinebot.common.domain.SeatType;
import java.util.List;

/** Geometry for one room. {@code columns} is the grid width in single-seat columns. */
public record GeneratedLayout(int columns, List<GeneratedRow> rows) {

    public GeneratedLayout {
        rows = List.copyOf(rows);
    }

    public int seatCount() {
        int count = 0;
        for (GeneratedRow row : rows) {
            count += row.seats().size();
        }
        return count;
    }

    public int people() {
        int people = 0;
        for (GeneratedRow row : rows) {
            for (GeneratedSeat seat : row.seats()) {
                people += seat.seatType() == SeatType.COUPLE ? 2 : 1;
            }
        }
        return people;
    }
}

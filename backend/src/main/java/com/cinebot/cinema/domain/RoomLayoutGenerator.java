package com.cinebot.cinema.domain;

import com.cinebot.common.domain.SeatType;
import java.util.ArrayList;
import java.util.List;

/**
 * Builds the five seed rooms (ARCHITECTURE §5.5). Rows are contiguous letters from A.
 * Couple seats sit in the back row and each occupies two single-seat columns (contract {@code Seat.col}).
 */
public final class RoomLayoutGenerator {

    private RoomLayoutGenerator() {
    }

    public static GeneratedLayout generate(RoomLayoutSpec spec) {
        if (spec.singleRowCount() < 1 || spec.singleRowCount() > 25
                || spec.seatsPerSingleRow() < 1 || spec.coupleSeats() < 1
                || spec.coupleSeats() * 2 != spec.seatsPerSingleRow()) {
            throw new IllegalArgumentException("layout");
        }
        List<GeneratedRow> rows = new ArrayList<>(spec.singleRowCount() + 1);
        for (int index = 0; index < spec.singleRowCount(); index++) {
            rows.add(singleRow(label(index), spec.seatsPerSingleRow()));
        }
        rows.add(coupleRow(label(spec.singleRowCount()), spec.coupleSeats()));
        int columns = 0;
        for (GeneratedRow row : rows) {
            int span = row.seatType() == SeatType.COUPLE ? 2 : 1;
            for (GeneratedSeat seat : row.seats()) {
                columns = Math.max(columns, seat.col() + span);
            }
        }
        return new GeneratedLayout(columns, rows);
    }

    private static GeneratedRow singleRow(String label, int count) {
        List<GeneratedSeat> seats = new ArrayList<>(count);
        for (int number = 1; number <= count; number++) {
            seats.add(new GeneratedSeat(label + number, number, number - 1, SeatType.SINGLE));
        }
        return new GeneratedRow(label, SeatType.SINGLE, seats);
    }

    private static GeneratedRow coupleRow(String label, int count) {
        List<GeneratedSeat> seats = new ArrayList<>(count);
        for (int number = 1; number <= count; number++) {
            seats.add(new GeneratedSeat(label + number, number, (number - 1) * 2, SeatType.COUPLE));
        }
        return new GeneratedRow(label, SeatType.COUPLE, seats);
    }

    private static String label(int index) {
        return Character.toString((char) ('A' + index));
    }
}

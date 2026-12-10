package com.cinebot.cinema.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.cinebot.common.domain.SeatType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class RoomLayoutGeneratorTest {

    @ParameterizedTest
    @CsvSource({
            "10,16,8,176,168,16,A,K",
            "9,14,7,140,133,14,A,J",
            "8,12,6,108,102,12,A,I",
            "6,10,5,70,65,10,A,G"
    })
    void countsMatchTheFiveRooms(
            int singleRows,
            int seatsPerRow,
            int coupleSeats,
            int people,
            int seats,
            int columns,
            String firstRow,
            String coupleRow) {
        GeneratedLayout layout = RoomLayoutGenerator.generate(new RoomLayoutSpec(singleRows, seatsPerRow, coupleSeats));
        assertThat(layout.people()).isEqualTo(people);
        assertThat(layout.seatCount()).isEqualTo(seats);
        assertThat(layout.columns()).isEqualTo(columns);
        assertThat(layout.rows()).hasSize(singleRows + 1);
        assertThat(layout.rows().get(0).label()).isEqualTo(firstRow);
        assertThat(layout.rows().get(0).seatType()).isEqualTo(SeatType.SINGLE);
        assertThat(layout.rows().get(0).seats()).hasSize(seatsPerRow);
        GeneratedRow back = layout.rows().get(singleRows);
        assertThat(back.label()).isEqualTo(coupleRow);
        assertThat(back.seatType()).isEqualTo(SeatType.COUPLE);
        assertThat(back.seats()).hasSize(coupleSeats);
        assertThat(back.seats().get(0).col()).isZero();
        assertThat(back.seats().get(1).col()).isEqualTo(2);
    }

    @Test
    void room1LabelsAndColumns() {
        GeneratedLayout layout = RoomLayoutGenerator.generate(new RoomLayoutSpec(10, 16, 8));
        GeneratedSeat first = layout.rows().get(0).seats().get(0);
        GeneratedSeat lastSingle = layout.rows().get(0).seats().get(15);
        GeneratedSeat couple = layout.rows().get(10).seats().get(1);
        assertThat(first.label()).isEqualTo("A1");
        assertThat(first.number()).isEqualTo(1);
        assertThat(first.col()).isZero();
        assertThat(lastSingle.label()).isEqualTo("A16");
        assertThat(lastSingle.col()).isEqualTo(15);
        assertThat(couple.label()).isEqualTo("K2");
        assertThat(couple.number()).isEqualTo(2);
        assertThat(couple.col()).isEqualTo(2);
        assertThat(layout.rows().get(9).label()).isEqualTo("J");
    }

    @Test
    void coupleRowMustFillTheSingleSeatWidth() {
        assertThatThrownBy(() -> RoomLayoutGenerator.generate(new RoomLayoutSpec(10, 16, 7)))
                .isInstanceOf(IllegalArgumentException.class);
    }
}

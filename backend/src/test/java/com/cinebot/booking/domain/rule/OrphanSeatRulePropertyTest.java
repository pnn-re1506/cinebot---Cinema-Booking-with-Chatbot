package com.cinebot.booking.domain.rule;

import static org.assertj.core.api.Assertions.assertThat;

import com.cinebot.common.domain.SeatType;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.RepetitionInfo;

class OrphanSeatRulePropertyTest {

    @RepeatedTest(80)
    void contiguousBlockThatDoesNotLeaveASingleGapIsValid(RepetitionInfo info) {
        Random random = new Random(2026_1111L + info.getCurrentRepetition());
        int width = 6 + random.nextInt(11);
        int left = gap(random, width);
        int right = gap(random, width);
        if (left + right >= width) {
            left = 0;
            right = 0;
        }
        Set<Long> selected = new HashSet<>();
        for (int number = left + 1; number <= width - right; number++) {
            selected.add((long) number);
        }
        OrphanResult result = OrphanSeatRule.evaluate(List.of(availableRow(width)), selected);
        assertThat(result.valid()).isTrue();
        assertThat(result.orphanSeats()).isEmpty();
    }

    @RepeatedTest(40)
    void leavingExactlyOneSeatAtEitherEndIsValid(RepetitionInfo info) {
        Random random = new Random(80_808L + info.getCurrentRepetition());
        int width = 2 + random.nextInt(15);
        boolean leaveLeft = random.nextBoolean();
        Set<Long> selected = new HashSet<>();
        for (int number = 1; number <= width; number++) {
            boolean leave = (leaveLeft && number == 1) || (!leaveLeft && number == width);
            if (!leave) {
                selected.add((long) number);
            }
        }
        assertThat(OrphanSeatRule.evaluate(List.of(availableRow(width)), selected).valid()).isTrue();
    }

    @RepeatedTest(60)
    void randomStatesStayInternallyConsistent(RepetitionInfo info) {
        Random random = new Random(0xB108_0000L + info.getCurrentRepetition());
        int width = 1 + random.nextInt(16);
        List<RowSeat> seats = new ArrayList<>();
        Set<Long> selected = new HashSet<>();
        SeatAvailability[] unavailable = {
            SeatAvailability.SOLD, SeatAvailability.BLOCKED, SeatAvailability.HELD_BY_OTHER
        };
        for (int number = 1; number <= width; number++) {
            int roll = random.nextInt(10);
            if (roll < unavailable.length) {
                seats.add(new RowSeat(number, number, unavailable[roll]));
            } else {
                seats.add(new RowSeat(number, number, SeatAvailability.AVAILABLE));
                if (roll >= 7) {
                    selected.add((long) number);
                }
            }
        }
        SeatRow row = new SeatRow("A", SeatType.SINGLE, seats);
        OrphanResult result = OrphanSeatRule.evaluate(List.of(row), selected);
        assertThat(OrphanSeatRule.evaluate(List.of(row), selected)).isEqualTo(result);
        assertThat(result.valid()).isEqualTo(result.orphanSeats().isEmpty());
        assertThat(result.orphanSeats())
                .isSortedAccordingTo(Comparator.comparing(OrphanSeat::row).thenComparingInt(OrphanSeat::seat));
        for (OrphanSeat orphan : result.orphanSeats()) {
            int index = orphan.seat() - 1;
            assertThat(seats.get(index).availability()).isEqualTo(SeatAvailability.AVAILABLE);
            assertThat(selected).doesNotContain(orphan.seatId());
            boolean neighborSelected = neighborSelected(seats, selected, index);
            assertThat(neighborSelected).isTrue();
        }
        Set<Long> filled = new HashSet<>(selected);
        for (OrphanSeat orphan : result.orphanSeats()) {
            filled.add(orphan.seatId());
        }
        OrphanResult after = OrphanSeatRule.evaluate(List.of(row), filled);
        if (!result.orphanSeats().isEmpty()) {
            Long[] previous = result.orphanSeats().stream().map(OrphanSeat::seatId).toArray(Long[]::new);
            assertThat(after.orphanSeats()).extracting(OrphanSeat::seatId).doesNotContain(previous);
        }
        SeatRow couple = new SeatRow("K", SeatType.COUPLE, seats);
        assertThat(OrphanSeatRule.evaluate(List.of(couple), selected).valid()).isTrue();
    }

    private static boolean neighborSelected(List<RowSeat> seats, Set<Long> selected, int index) {
        boolean left = index > 0 && selected.contains(seats.get(index - 1).seatId());
        boolean right = index + 1 < seats.size() && selected.contains(seats.get(index + 1).seatId());
        return left || right;
    }

    private static int gap(Random random, int width) {
        if (random.nextBoolean()) {
            return 0;
        }
        return 2 + random.nextInt(Math.max(1, width / 3));
    }

    private static SeatRow availableRow(int width) {
        List<RowSeat> seats = new ArrayList<>();
        for (int number = 1; number <= width; number++) {
            seats.add(new RowSeat(number, number, SeatAvailability.AVAILABLE));
        }
        return new SeatRow("A", SeatType.SINGLE, seats);
    }
}

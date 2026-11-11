package com.cinebot.booking.infra.occupancy;

import static org.assertj.core.api.Assertions.assertThat;

import com.cinebot.cinema.application.LayoutRow;
import com.cinebot.cinema.application.LayoutSeat;
import com.cinebot.cinema.application.RoomLayout;
import com.cinebot.common.domain.SeatType;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class WalkInSeatSelectorTest {

    @ParameterizedTest
    @ValueSource(ints = {0, 1, 15, 16, 20, 25, 30, 34, 35, 50, 100})
    void selectionHitsTheRoundedPercentAndLeavesNoOrphan(int percent) {
        RoomLayout layout = layout();
        int active = 10 + 7 + 4;
        for (long seed = 0; seed < 40; seed++) {
            List<LayoutSeat> selected = WalkInSeatSelector.select(layout, percent, seed);
            assertThat(selected).hasSize(WalkInSeatSelector.targetCount(active, percent));
            assertThat(selected.stream().allMatch(LayoutSeat::active)).isTrue();
            Set<Long> ids = selected.stream().map(LayoutSeat::id).collect(Collectors.toSet());
            assertThat(OrphanRuleChecker.orphans(OrphanRuleChecker.fromLayout(layout, ids)))
                    .as("seed %s percent %s", seed, percent)
                    .isEmpty();
        }
    }

    @Test
    void sameSeedRepeatsTheSameSeats() {
        RoomLayout layout = layout();
        assertThat(WalkInSeatSelector.select(layout, 35, 7L))
                .containsExactlyElementsOf(WalkInSeatSelector.select(layout, 35, 7L));
    }

    private static RoomLayout layout() {
        List<LayoutSeat> singles = new ArrayList<>();
        for (int number = 1; number <= 10; number++) {
            singles.add(seat(number, "A", number, SeatType.SINGLE, true));
        }
        List<LayoutSeat> gapped = new ArrayList<>();
        for (int number = 1; number <= 8; number++) {
            gapped.add(seat(100 + number, "B", number, SeatType.SINGLE, number != 4));
        }
        List<LayoutSeat> couples = new ArrayList<>();
        for (int number = 1; number <= 4; number++) {
            couples.add(seat(200 + number, "K", number, SeatType.COUPLE, true));
        }
        return new RoomLayout(1, "Room 1", 15, 10, List.of(
                new LayoutRow("A", SeatType.SINGLE, singles),
                new LayoutRow("B", SeatType.SINGLE, gapped),
                new LayoutRow("K", SeatType.COUPLE, couples)));
    }

    private static LayoutSeat seat(long id, String row, int number, SeatType type, boolean active) {
        return new LayoutSeat(id, row + number, number, number, type, active);
    }
}

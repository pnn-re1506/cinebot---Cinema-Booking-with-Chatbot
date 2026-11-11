package com.cinebot.common.fallback;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.entry;

import java.util.List;
import org.junit.jupiter.api.Test;

class ShowtimeOccupancyFallbackTest {

    private final ShowtimeOccupancyFallback fallback = new ShowtimeOccupancyFallback();

    @Test
    void unavailableUnitsAreZeroForEveryShowtime() {
        assertThat(fallback.unavailableUnits(List.of(4L, 5L))).containsExactly(entry(4L, 0), entry(5L, 0));
    }

    @Test
    void walkInSimulationIsNotAvailableYet() {
        assertThatThrownBy(() -> fallback.simulateWalkIn(1L, 1L, 20, 1L))
                .isInstanceOf(UnsupportedOperationException.class)
                .hasMessage("ShowtimeOccupancy not implemented yet (task B3)");
    }
}

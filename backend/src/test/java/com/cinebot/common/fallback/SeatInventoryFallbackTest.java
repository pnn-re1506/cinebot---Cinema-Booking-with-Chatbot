package com.cinebot.common.fallback;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.cinebot.booking.application.SeatInventoryUnavailableException;
import java.time.Duration;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class SeatInventoryFallbackTest {

    private final SeatInventoryFallback fallback = new SeatInventoryFallback();

    @Test
    void readsAreNeutral() {
        assertThat(fallback.heldCount(9L)).isZero();
        assertThat(fallback.snapshot(9L, Set.of("A"), Set.of(1L)).soldSeatIds()).isEmpty();
    }

    @Test
    void writesReportTheInventoryAsUnavailable() {
        assertThatThrownBy(() -> fallback.commitHold(1L, UUID.randomUUID(), Map.of(), Map.of(), Duration.ofMinutes(10)))
                .isInstanceOf(SeatInventoryUnavailableException.class);
    }
}

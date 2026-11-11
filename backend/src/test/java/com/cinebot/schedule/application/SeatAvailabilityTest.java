package com.cinebot.schedule.application;

import static org.assertj.core.api.Assertions.assertThat;

import com.cinebot.schedule.domain.ShowtimeAvailability;
import org.junit.jupiter.api.Test;

class SeatAvailabilityTest {

    @Test
    void almostFullIsStrictlyUnderTenPercent() {
        assertThat(SeatAvailability.of(true, 20, 20)).isEqualTo(ShowtimeAvailability.AVAILABLE);
        assertThat(SeatAvailability.of(true, 2, 20)).isEqualTo(ShowtimeAvailability.AVAILABLE);
        assertThat(SeatAvailability.of(true, 1, 20)).isEqualTo(ShowtimeAvailability.ALMOST_FULL);
        assertThat(SeatAvailability.of(true, 1, 11)).isEqualTo(ShowtimeAvailability.ALMOST_FULL);
        assertThat(SeatAvailability.of(true, 0, 20)).isEqualTo(ShowtimeAvailability.SOLD_OUT);
        assertThat(SeatAvailability.of(true, 0, 0)).isEqualTo(ShowtimeAvailability.SOLD_OUT);
        assertThat(SeatAvailability.of(false, 0, 20)).isEqualTo(ShowtimeAvailability.SALES_CLOSED);
        assertThat(SeatAvailability.of(false, 10, 20)).isEqualTo(ShowtimeAvailability.SALES_CLOSED);
        assertThat(SeatAvailability.seatsLeft(6, 1)).isEqualTo(5);
        assertThat(SeatAvailability.seatsLeft(6, 9)).isZero();
    }
}

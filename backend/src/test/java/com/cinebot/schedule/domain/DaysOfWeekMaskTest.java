package com.cinebot.schedule.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.DayOfWeek;
import org.junit.jupiter.api.Test;

class DaysOfWeekMaskTest {

    @Test
    void bitZeroIsMondayAndBitSixIsSunday() {
        assertThat(DaysOfWeekMask.bit(DayOfWeek.MONDAY)).isEqualTo(1);
        assertThat(DaysOfWeekMask.bit(DayOfWeek.TUESDAY)).isEqualTo(2);
        assertThat(DaysOfWeekMask.bit(DayOfWeek.SUNDAY)).isEqualTo(64);
        short all = DaysOfWeekMask.fromTokens(java.util.List.of("MON", "TUE", "WED", "THU", "FRI", "SAT", "SUN"));
        assertThat(all).isEqualTo((short) 127);
        assertThat(DaysOfWeekMask.includes(all, DayOfWeek.WEDNESDAY)).isTrue();
        assertThat(DaysOfWeekMask.includes(DaysOfWeekMask.fromTokens(java.util.List.of("FRI")), DayOfWeek.MONDAY)).isFalse();
    }

    @Test
    void unknownTokenIsRejected() {
        assertThatThrownBy(() -> DaysOfWeekMask.fromTokens(java.util.List.of("FUNDAY")))
                .isInstanceOf(IllegalArgumentException.class);
    }
}

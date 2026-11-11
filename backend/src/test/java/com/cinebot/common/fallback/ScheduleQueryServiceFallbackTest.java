package com.cinebot.common.fallback;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class ScheduleQueryServiceFallbackTest {

    @Test
    void showtimeIsEmpty() {
        assertThat(new ScheduleQueryServiceFallback().findShowtime(1L)).isEmpty();
    }
}

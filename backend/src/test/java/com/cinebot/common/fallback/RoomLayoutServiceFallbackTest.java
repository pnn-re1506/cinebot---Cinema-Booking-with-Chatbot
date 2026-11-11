package com.cinebot.common.fallback;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class RoomLayoutServiceFallbackTest {

    @Test
    void layoutIsNotAvailableYet() {
        assertThatThrownBy(() -> new RoomLayoutServiceFallback().getLayout(1L))
                .isInstanceOf(UnsupportedOperationException.class)
                .hasMessage("RoomLayoutService not implemented yet (task B2)");
    }
}

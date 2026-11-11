package com.cinebot.common.fallback;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class NotificationServiceFallbackTest {

    @Test
    void enqueueIsNotAvailableYet() {
        assertThatThrownBy(() -> new NotificationServiceFallback().enqueue(null))
                .isInstanceOf(UnsupportedOperationException.class)
                .hasMessage("NotificationService not implemented yet (task B7)");
    }
}

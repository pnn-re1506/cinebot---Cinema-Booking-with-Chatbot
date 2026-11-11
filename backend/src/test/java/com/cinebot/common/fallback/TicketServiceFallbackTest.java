package com.cinebot.common.fallback;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.UUID;
import org.junit.jupiter.api.Test;

class TicketServiceFallbackTest {

    @Test
    void issuingIsNotAvailableYet() {
        assertThatThrownBy(() -> new TicketServiceFallback().issue(UUID.randomUUID()))
                .isInstanceOf(UnsupportedOperationException.class)
                .hasMessage("TicketService not implemented yet (task B7)");
    }
}

package com.cinebot.common.fallback;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import org.junit.jupiter.api.Test;

class PricingServiceFallbackTest {

    @Test
    void quoteIsNotAvailableYet() {
        assertThatThrownBy(() -> new PricingServiceFallback().quote(Instant.parse("2020-01-01T00:00:00Z")))
                .isInstanceOf(UnsupportedOperationException.class)
                .hasMessage("PricingService not implemented yet (task B1)");
    }
}

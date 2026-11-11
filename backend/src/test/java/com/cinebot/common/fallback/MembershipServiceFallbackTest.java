package com.cinebot.common.fallback;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class MembershipServiceFallbackTest {

    private final MembershipServiceFallback fallback = new MembershipServiceFallback();
    private final Instant at = Instant.parse("2020-01-01T00:00:00Z");

    @Test
    void snackDiscountIsZero() {
        assertThat(fallback.snackDiscountPct(null, at)).isZero();
    }

    @Test
    void earningIsNotAvailableYet() {
        assertThatThrownBy(() -> fallback.earn(1L, UUID.randomUUID(), 1000L, at))
                .isInstanceOf(UnsupportedOperationException.class)
                .hasMessage("MembershipService not implemented yet (task B8)");
    }
}

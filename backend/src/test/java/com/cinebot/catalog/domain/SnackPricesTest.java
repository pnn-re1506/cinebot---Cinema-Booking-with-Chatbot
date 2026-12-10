package com.cinebot.catalog.domain;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class SnackPricesTest {

    @Test
    void roundsDownToTheNearestThousand() {
        assertThat(SnackPrices.discountedUnitPrice(79_000, 0)).isEqualTo(79_000);
        assertThat(SnackPrices.discountedUnitPrice(79_000, 15)).isEqualTo(67_000);
    }
}

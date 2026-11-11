package com.cinebot.schedule.application;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class RollingShowtimeGeneratorPercentTest {

    @Test
    void generatedOccupancyStaysBetween15And35() {
        for (long seed = -30; seed < 400; seed++) {
            assertThat(RollingShowtimeGenerator.occupancyPercent(seed, 15, 35)).isBetween(15, 35);
        }
    }
}

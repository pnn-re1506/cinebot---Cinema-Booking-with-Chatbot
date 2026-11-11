package com.cinebot.pricing.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.cinebot.IntegrationTestBase;
import com.cinebot.common.domain.DayType;
import java.time.OffsetDateTime;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class PricingServiceTest extends IntegrationTestBase {

    @Autowired
    private PricingService pricingService;

    @Test
    void quoteUsesTheSeededPolicyAndTheLocalStartDate() {
        assertThat(pricingService).isInstanceOf(PricingServiceImpl.class);

        PriceQuote tuesday = pricingService.quote(at("2026-11-10T19:00:00+07:00"));
        assertThat(tuesday.policyId()).isEqualTo(1L);
        assertThat(tuesday.dayType()).isEqualTo(DayType.DISCOUNT_DAY);
        assertThat(tuesday.adult()).isEqualTo(45_000L);
        assertThat(tuesday.student()).isEqualTo(45_000L);
        assertThat(tuesday.couple()).isEqualTo(100_000L);
        assertThat(tuesday.holdMinutes()).isEqualTo(10);
        assertThat(tuesday.pointsRatePct()).isEqualTo(5);
        assertThat(tuesday.vipThresholdPoints()).isEqualTo(50_000L);
        assertThat(tuesday.vipSnackDiscountPct()).isEqualTo(15);

        PriceQuote sunday = pricingService.quote(at("2026-11-15T00:30:00+07:00"));
        assertThat(sunday.dayType()).isEqualTo(DayType.WEEKEND);
        assertThat(sunday.adult()).isEqualTo(65_000L);
        assertThat(sunday.couple()).isEqualTo(140_000L);

        PriceQuote monday = pricingService.quote(at("2026-11-09T19:00:00+07:00"));
        assertThat(monday.dayType()).isEqualTo(DayType.WEEKDAY);
        assertThat(monday.adult()).isEqualTo(55_000L);
        assertThat(monday.couple()).isEqualTo(120_000L);

        PriceQuote boundary = pricingService.quote(at("2020-01-01T00:00:00+07:00"));
        assertThat(boundary.policyId()).isEqualTo(1L);
        assertThat(boundary.dayType()).isEqualTo(DayType.WEEKDAY);
        assertThat(boundary.adult()).isEqualTo(55_000L);
    }

    @Test
    void quoteBeforeEveryPolicyFails() {
        assertThatThrownBy(() -> pricingService.quote(at("2019-12-31T16:59:59Z")))
                .isInstanceOf(IllegalStateException.class);
    }

    private static java.time.Instant at(String text) {
        return OffsetDateTime.parse(text).toInstant();
    }
}

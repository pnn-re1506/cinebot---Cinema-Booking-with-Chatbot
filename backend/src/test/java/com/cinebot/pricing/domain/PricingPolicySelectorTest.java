package com.cinebot.pricing.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.DayOfWeek;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;

class PricingPolicySelectorTest {

    @Test
    void laterEffectivePolicyReplacesTheEarlierOne() {
        PricingPolicy first = policy(1, "2020-01-01T00:00:00Z", 45_000);
        PricingPolicy second = policy(2, "2026-01-01T00:00:00Z", 70_000);
        PricingPolicy selected = PricingPolicySelector.effectiveAt(List.of(second, first), Instant.parse("2026-06-01T00:00:00Z"));
        assertThat(selected.id()).isEqualTo(2L);
        assertThat(selected.adultWeekday()).isEqualTo(70_000L);
    }

    @Test
    void futurePolicyIsIgnored() {
        PricingPolicy current = policy(1, "2020-01-01T00:00:00Z", 55_000);
        PricingPolicy future = policy(2, "2027-01-01T00:00:00Z", 80_000);
        PricingPolicy selected = PricingPolicySelector.effectiveAt(List.of(current, future), Instant.parse("2026-06-01T00:00:00Z"));
        assertThat(selected.id()).isEqualTo(1L);
    }

    @Test
    void sameEffectiveInstantUsesTheGreaterId() {
        PricingPolicy low = policy(3, "2026-01-01T00:00:00Z", 10_000);
        PricingPolicy high = policy(9, "2026-01-01T00:00:00Z", 20_000);
        Instant at = Instant.parse("2026-01-01T00:00:00Z");
        assertThat(PricingPolicySelector.effectiveAt(List.of(low, high), at).id()).isEqualTo(9L);
    }

    @Test
    void exactEffectiveInstantIsIncluded() {
        PricingPolicy policy = policy(4, "2026-05-01T00:00:00Z", 55_000);
        assertThat(PricingPolicySelector.effectiveAt(List.of(policy), policy.effectiveFrom()).id()).isEqualTo(4L);
    }

    @Test
    void missingPolicyFails() {
        assertThatThrownBy(() -> PricingPolicySelector.effectiveAt(List.of(), Instant.EPOCH))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void weekendIsNotADiscountDay() {
        assertThatThrownBy(() -> DiscountDay.parse("SAT")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> DiscountDay.code(DayOfWeek.SUNDAY)).isInstanceOf(IllegalArgumentException.class);
    }

    private static PricingPolicy policy(long id, String effectiveFrom, long adultWeekday) {
        return new PricingPolicy(
                id,
                Instant.parse(effectiveFrom),
                DayOfWeek.TUESDAY,
                45_000,
                adultWeekday,
                65_000,
                45_000,
                10_000,
                5,
                50_000,
                15,
                10);
    }
}

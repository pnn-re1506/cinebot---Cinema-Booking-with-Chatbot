package com.cinebot.pricing.domain;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/**
 * Chooses the policy in force at a showtime start: the greatest {@code effectiveFrom} that is not after that instant.
 * The same {@code effectiveFrom} resolves to the greatest id.
 */
public final class PricingPolicySelector {

    private PricingPolicySelector() {
    }

    public static PricingPolicy effectiveAt(List<PricingPolicy> policies, Instant at) {
        Objects.requireNonNull(policies, "policies");
        Objects.requireNonNull(at, "at");
        return policies.stream()
                .filter(policy -> !policy.effectiveFrom().isAfter(at))
                .max(Comparator.comparing(PricingPolicy::effectiveFrom)
                        .thenComparing(PricingPolicy::id, Comparator.nullsFirst(Long::compare)))
                .orElseThrow(() -> new IllegalStateException("No pricing policy is effective"));
    }
}

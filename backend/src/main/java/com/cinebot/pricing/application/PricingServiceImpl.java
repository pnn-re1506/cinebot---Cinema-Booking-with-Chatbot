package com.cinebot.pricing.application;

import com.cinebot.pricing.domain.DayPrices;
import com.cinebot.pricing.domain.DayTypeResolver;
import com.cinebot.pricing.domain.PriceCalculator;
import com.cinebot.pricing.domain.PricingPolicy;
import com.cinebot.pricing.domain.PricingPolicySelector;
import com.cinebot.pricing.infra.PricingPolicyEntity;
import com.cinebot.pricing.infra.PricingPolicyRepository;
import java.time.Instant;
import java.util.Objects;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Loads {@code pricing_policies} and quotes the version in force at the showtime start (BR-02, BR-04).
 * The port takes only {@code startsAt}, so that instant selects the policy and the local day type.
 */
@Service
@Transactional(readOnly = true)
public class PricingServiceImpl implements PricingService {

    private final PricingPolicyRepository policies;
    private final PriceCalculator calculator;

    public PricingServiceImpl(PricingPolicyRepository policies) {
        this.policies = policies;
        this.calculator = new PriceCalculator(new DayTypeResolver());
    }

    @Override
    public PriceQuote quote(Instant startsAt) {
        Objects.requireNonNull(startsAt, "startsAt");
        PricingPolicy policy = PricingPolicySelector.effectiveAt(
                policies.findAll().stream().map(PricingPolicyEntity::toDomain).toList(), startsAt);
        if (policy.id() == null) {
            throw new IllegalStateException("pricing policy has no id");
        }
        DayPrices prices = calculator.prices(policy, startsAt);
        return new PriceQuote(
                policy.id(),
                prices.dayType(),
                prices.adult(),
                prices.student(),
                prices.couple(),
                policy.holdMinutes(),
                policy.pointsRatePct(),
                policy.vipThresholdPoints(),
                policy.vipSnackDiscountPct());
    }
}

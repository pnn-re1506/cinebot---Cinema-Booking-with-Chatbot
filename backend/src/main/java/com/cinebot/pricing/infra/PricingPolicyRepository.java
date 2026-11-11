package com.cinebot.pricing.infra;

import org.springframework.data.jpa.repository.JpaRepository;

public interface PricingPolicyRepository extends JpaRepository<PricingPolicyEntity, Long> {
}

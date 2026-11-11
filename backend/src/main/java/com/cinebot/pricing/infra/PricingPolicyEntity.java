package com.cinebot.pricing.infra;

import com.cinebot.pricing.domain.DiscountDay;
import com.cinebot.pricing.domain.PricingPolicy;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** Row of {@code pricing_policies}. Mapped for {@code ddl-auto=validate}; the table is created by Flyway V1. */
@Entity
@Table(name = "pricing_policies")
public class PricingPolicyEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "effective_from", nullable = false)
    private Instant effectiveFrom;

    @JdbcTypeCode(SqlTypes.LONGVARCHAR)
    @Column(name = "discount_day_of_week", nullable = false)
    private String discountDayOfWeek;

    @Column(name = "adult_discount_day", nullable = false)
    private long adultDiscountDay;

    @Column(name = "adult_weekday", nullable = false)
    private long adultWeekday;

    @Column(name = "adult_weekend", nullable = false)
    private long adultWeekend;

    @Column(name = "student_price", nullable = false)
    private long studentPrice;

    @Column(name = "couple_surcharge", nullable = false)
    private long coupleSurcharge;

    @Column(name = "points_rate_pct", nullable = false)
    private int pointsRatePct;

    @Column(name = "vip_threshold_points", nullable = false)
    private long vipThresholdPoints;

    @Column(name = "vip_snack_discount_pct", nullable = false)
    private int vipSnackDiscountPct;

    @Column(name = "hold_minutes", nullable = false)
    private int holdMinutes;

    @Column(name = "created_by")
    private Long createdBy;

    protected PricingPolicyEntity() {
    }

    public PricingPolicy toDomain() {
        return new PricingPolicy(
                id,
                effectiveFrom,
                DiscountDay.parse(discountDayOfWeek),
                adultDiscountDay,
                adultWeekday,
                adultWeekend,
                studentPrice,
                coupleSurcharge,
                pointsRatePct,
                vipThresholdPoints,
                vipSnackDiscountPct,
                holdMinutes);
    }
}

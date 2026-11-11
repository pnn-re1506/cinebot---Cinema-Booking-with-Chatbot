package com.cinebot.pricing.domain;

import com.cinebot.common.domain.DayType;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** Ticket and booking totals from a pricing policy (BR-02, BR-03, BR-16, BR-19). */
public final class PriceCalculator {

    private final DayTypeResolver dayTypes;

    public PriceCalculator() {
        this(new DayTypeResolver());
    }

    public PriceCalculator(DayTypeResolver dayTypes) {
        this.dayTypes = Objects.requireNonNull(dayTypes, "dayTypes");
    }

    public DayPrices prices(PricingPolicy policy, Instant startsAt) {
        Objects.requireNonNull(policy, "policy");
        DayType dayType = dayTypes.resolve(startsAt, policy.discountDay());
        long adult = switch (dayType) {
            case DISCOUNT_DAY -> policy.adultDiscountDay();
            case WEEKDAY -> policy.adultWeekday();
            case WEEKEND -> policy.adultWeekend();
        };
        long couple = Math.addExact(Math.multiplyExact(adult, 2L), policy.coupleSurcharge());
        return new DayPrices(dayType, adult, policy.studentPrice(), couple);
    }

    public BookingPrice quote(
            PricingPolicy policy,
            Instant startsAt,
            int adult,
            int student,
            int couple,
            List<SnackLine> snacks,
            boolean vip) {
        Objects.requireNonNull(snacks, "snacks");
        if (adult < 0 || student < 0 || couple < 0) {
            throw new IllegalArgumentException("negative ticket count");
        }
        SnackDiscount.checkLines(snacks).ifPresent(violation -> {
            throw new IllegalArgumentException(violation.name());
        });
        DayPrices prices = prices(policy, startsAt);
        long ticketSubtotal = Math.addExact(
                Math.addExact(Math.multiplyExact(prices.adult(), adult), Math.multiplyExact(prices.student(), student)),
                Math.multiplyExact(prices.couple(), couple));
        int discountPct = vip ? policy.vipSnackDiscountPct() : 0;
        List<PricedSnackLine> lines = new ArrayList<>(snacks.size());
        long snackSubtotal = 0;
        long snackDiscount = 0;
        for (SnackLine snack : snacks) {
            PricedSnackLine priced = SnackDiscount.price(snack, discountPct);
            lines.add(priced);
            snackSubtotal = Math.addExact(snackSubtotal, Math.multiplyExact(snack.unitPrice(), snack.quantity()));
            long perUnitOff = snack.unitPrice() - priced.discountedUnitPrice();
            snackDiscount = Math.addExact(snackDiscount, Math.multiplyExact(perUnitOff, snack.quantity()));
        }
        long total = Math.subtractExact(Math.addExact(ticketSubtotal, snackSubtotal), snackDiscount);
        long points = Math.multiplyExact(ticketSubtotal, policy.pointsRatePct()) / 100L;
        return new BookingPrice(prices.dayType(), ticketSubtotal, lines, snackSubtotal, snackDiscount, total, points);
    }
}

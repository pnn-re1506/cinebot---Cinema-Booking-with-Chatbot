package com.cinebot.pricing.domain;

import com.cinebot.common.domain.DayType;
import java.util.List;

/**
 * Booking money in VND. Snack subtotal is before discount. {@code pointsIfMember} is earned on tickets only (BR-16).
 */
public record BookingPrice(
        DayType dayType,
        long ticketSubtotal,
        List<PricedSnackLine> snackLines,
        long snackSubtotal,
        long snackDiscount,
        long total,
        long pointsIfMember) {

    public BookingPrice {
        snackLines = List.copyOf(snackLines);
    }
}

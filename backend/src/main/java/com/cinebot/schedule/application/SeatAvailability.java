package com.cinebot.schedule.application;

import com.cinebot.schedule.domain.ShowtimeAvailability;

/** Maps seats-left to the contract badge. ALMOST_FULL is strictly under 10% left (DESIGN §6.2). */
public final class SeatAvailability {

    /** BR-05. Exposed as {@code maxSeatUnits} on showtime detail. */
    public static final int MAX_SEAT_UNITS = 8;

    static final int ALMOST_FULL_PERCENT = 10;

    private SeatAvailability() {
    }

    public static ShowtimeAvailability of(boolean salesOpen, int seatsLeft, int totalSeats) {
        if (!salesOpen) {
            return ShowtimeAvailability.SALES_CLOSED;
        }
        if (totalSeats <= 0 || seatsLeft <= 0) {
            return ShowtimeAvailability.SOLD_OUT;
        }
        if ((long) seatsLeft * 100 < (long) totalSeats * ALMOST_FULL_PERCENT) {
            return ShowtimeAvailability.ALMOST_FULL;
        }
        return ShowtimeAvailability.AVAILABLE;
    }

    public static int seatsLeft(int totalSeats, int unavailableUnits) {
        return Math.max(0, totalSeats - Math.max(0, unavailableUnits));
    }
}

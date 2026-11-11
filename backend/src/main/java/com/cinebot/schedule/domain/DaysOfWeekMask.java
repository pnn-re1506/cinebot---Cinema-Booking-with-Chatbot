package com.cinebot.schedule.domain;

import java.time.DayOfWeek;
import java.util.List;
import java.util.Locale;

/**
 * {@code showtime_templates.days_of_week}: bit 0 is Monday (ARCHITECTURE §5.2).
 */
public final class DaysOfWeekMask {

    private static final List<String> TOKENS = List.of("MON", "TUE", "WED", "THU", "FRI", "SAT", "SUN");

    private DaysOfWeekMask() {
    }

    public static int bit(DayOfWeek day) {
        return 1 << (day.getValue() - 1);
    }

    public static boolean includes(short mask, DayOfWeek day) {
        return (mask & bit(day)) != 0;
    }

    /**
     * @param tokens contract day names ({@code MON} … {@code SUN})
     * @throws IllegalArgumentException when a token is not one of those names
     */
    public static short fromTokens(List<String> tokens) {
        int mask = 0;
        for (String token : tokens) {
            if (token == null) {
                throw new IllegalArgumentException("null day");
            }
            int index = TOKENS.indexOf(token.trim().toUpperCase(Locale.ROOT));
            if (index < 0) {
                throw new IllegalArgumentException(token);
            }
            mask |= 1 << index;
        }
        return (short) mask;
    }
}

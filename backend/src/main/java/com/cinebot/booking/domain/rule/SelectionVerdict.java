package com.cinebot.booking.domain.rule;

import java.util.Objects;

/** Result of {@link SeatSelection#validate}. Units count seats; people count couple seats as two. */
public record SelectionVerdict(boolean valid, SelectionViolation violation, int units, int people) {

    public SelectionVerdict {
        if (valid == (violation != null)) {
            throw new IllegalArgumentException("violation");
        }
        if (units < 0 || people < 0) {
            throw new IllegalArgumentException("counts");
        }
    }

    public static SelectionVerdict accepted(int units, int people) {
        return new SelectionVerdict(true, null, units, people);
    }

    public static SelectionVerdict rejected(SelectionViolation violation, int units, int people) {
        return new SelectionVerdict(false, Objects.requireNonNull(violation, "violation"), units, people);
    }
}

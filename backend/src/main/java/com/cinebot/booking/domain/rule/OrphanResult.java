package com.cinebot.booking.domain.rule;

import java.util.List;

/** BR-08 outcome. {@code valid} is true exactly when {@code orphanSeats} is empty. */
public record OrphanResult(List<OrphanSeat> orphanSeats) {

    public OrphanResult {
        orphanSeats = List.copyOf(orphanSeats);
    }

    public boolean valid() {
        return orphanSeats.isEmpty();
    }
}

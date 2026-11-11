package com.cinebot.booking.domain.rule;

import com.cinebot.common.domain.TicketType;
import java.util.Objects;

/** Ticket type assigned to one selected seat (BR-06). */
public record AssignedTicket(long seatId, String rowLabel, int seatNumber, TicketType ticketType) {

    public AssignedTicket {
        Objects.requireNonNull(rowLabel, "rowLabel");
        Objects.requireNonNull(ticketType, "ticketType");
    }
}

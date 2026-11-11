package com.cinebot.booking.domain.rule;

/** Requested ticket quantities. Single seats must equal {@code adult + student} (BR-06, BR-07). */
public record TicketCounts(int adult, int student, int couple) {

    public TicketCounts {
        if (adult < 0 || student < 0 || couple < 0) {
            throw new IllegalArgumentException("negative ticket count");
        }
    }
}

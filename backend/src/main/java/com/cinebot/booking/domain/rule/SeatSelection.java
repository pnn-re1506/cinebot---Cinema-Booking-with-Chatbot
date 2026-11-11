package com.cinebot.booking.domain.rule;

import com.cinebot.common.domain.SeatType;
import com.cinebot.common.domain.TicketType;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Pure booking-size and ticket-assignment checks (BR-05, BR-06, BR-07).
 *
 * <p>Each selected seat is one unit. A couple seat is one unit and two people. A booking needs 1 to
 * {@link #MAX_UNITS} units. Single seats must equal adult + student, and couple seats must equal the couple quantity.
 * Violations are reported in that order: empty, too many units, then a count mismatch.
 * {@link #assign} sorts by row label then seat number and marks the first N single seats as student.
 */
public final class SeatSelection {

    public static final int MIN_UNITS = 1;
    public static final int MAX_UNITS = 8;
    public static final int COUPLE_PEOPLE = 2;

    private SeatSelection() {
    }

    public static SelectionVerdict validate(List<SelectedSeat> seats, TicketCounts counts) {
        Objects.requireNonNull(seats, "seats");
        Objects.requireNonNull(counts, "counts");
        requireDistinctSeats(seats);
        int singles = 0;
        int couples = 0;
        for (SelectedSeat seat : seats) {
            if (seat.seatType() == SeatType.COUPLE) {
                couples++;
            } else {
                singles++;
            }
        }
        int units = seats.size();
        int people = singles + couples * COUPLE_PEOPLE;
        if (units < MIN_UNITS) {
            return SelectionVerdict.rejected(SelectionViolation.NO_SEATS, units, people);
        }
        if (units > MAX_UNITS) {
            return SelectionVerdict.rejected(SelectionViolation.TOO_MANY_UNITS, units, people);
        }
        if (singles != counts.adult() + counts.student() || couples != counts.couple()) {
            return SelectionVerdict.rejected(SelectionViolation.TICKET_COUNT_MISMATCH, units, people);
        }
        return SelectionVerdict.accepted(units, people);
    }

    public static List<AssignedTicket> assign(List<SelectedSeat> seats, TicketCounts counts) {
        SelectionVerdict verdict = validate(seats, counts);
        if (!verdict.valid()) {
            throw new IllegalArgumentException(verdict.violation().name());
        }
        List<SelectedSeat> sorted = seats.stream()
                .sorted(Comparator.comparing(SelectedSeat::rowLabel)
                        .thenComparingInt(SelectedSeat::seatNumber)
                        .thenComparingLong(SelectedSeat::seatId))
                .toList();
        int studentsLeft = counts.student();
        List<AssignedTicket> assigned = new ArrayList<>(sorted.size());
        for (SelectedSeat seat : sorted) {
            TicketType ticketType = ticketType(seat, studentsLeft);
            if (ticketType == TicketType.STUDENT) {
                studentsLeft--;
            }
            assigned.add(new AssignedTicket(seat.seatId(), seat.rowLabel(), seat.seatNumber(), ticketType));
        }
        return List.copyOf(assigned);
    }

    private static TicketType ticketType(SelectedSeat seat, int studentsLeft) {
        if (seat.seatType() == SeatType.COUPLE) {
            return TicketType.COUPLE;
        }
        if (studentsLeft > 0) {
            return TicketType.STUDENT;
        }
        return TicketType.ADULT;
    }

    private static void requireDistinctSeats(List<SelectedSeat> seats) {
        Set<Long> seen = new HashSet<>();
        for (SelectedSeat seat : seats) {
            if (!seen.add(seat.seatId())) {
                throw new IllegalArgumentException("duplicate seat id");
            }
        }
    }
}

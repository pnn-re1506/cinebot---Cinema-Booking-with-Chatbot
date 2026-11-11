package com.cinebot.booking.domain.rule;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.cinebot.common.domain.SeatType;
import com.cinebot.common.domain.TicketType;
import com.cinebot.support.SharedFixtures;
import com.fasterxml.jackson.databind.JsonNode;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class SeatSelectionTest {

    @ParameterizedTest(name = "{0}")
    @MethodSource("assignmentCases")
    void assignsTicketsFromFixture(String id, JsonNode testCase) {
        List<SelectedSeat> seats = new ArrayList<>();
        long nextId = 1;
        for (JsonNode seat : testCase.get("seats")) {
            seats.add(parse(nextId++, seat.get("label").asText(), SeatType.valueOf(seat.get("seatType").asText())));
        }
        TicketCounts counts = counts(testCase.get("quantities"));
        List<String> actual = SeatSelection.assign(seats, counts).stream()
                .map(ticket -> ticket.rowLabel() + ticket.seatNumber() + " " + ticket.ticketType())
                .toList();
        List<String> expected = new ArrayList<>();
        for (JsonNode item : testCase.get("expected")) {
            expected.add(item.get("label").asText() + " " + item.get("ticketType").asText());
        }
        assertThat(actual).containsExactlyElementsOf(expected);
        assertThat(SeatSelection.validate(seats, counts).valid()).isTrue();
    }

    @Test
    void coupleSeatIsOneUnitAndTwoPeople() {
        List<SelectedSeat> seats = List.of(
                new SelectedSeat(1, "K", 1, SeatType.COUPLE),
                new SelectedSeat(2, "A", 1, SeatType.SINGLE));
        SelectionVerdict verdict = SeatSelection.validate(seats, new TicketCounts(1, 0, 1));
        assertThat(verdict.valid()).isTrue();
        assertThat(verdict.units()).isEqualTo(2);
        assertThat(verdict.people()).isEqualTo(3);
    }

    @Test
    void eightCoupleSeatsAreTheMaximum() {
        List<SelectedSeat> seats = new ArrayList<>();
        for (int number = 1; number <= SeatSelection.MAX_UNITS; number++) {
            seats.add(new SelectedSeat(number, "K", number, SeatType.COUPLE));
        }
        SelectionVerdict verdict = SeatSelection.validate(seats, new TicketCounts(0, 0, 8));
        assertThat(verdict.valid()).isTrue();
        assertThat(verdict.units()).isEqualTo(8);
        assertThat(verdict.people()).isEqualTo(16);
    }

    @Test
    void emptySelectionIsRejectedBeforeACountMismatch() {
        SelectionVerdict verdict = SeatSelection.validate(List.of(), new TicketCounts(2, 0, 0));
        assertThat(verdict.valid()).isFalse();
        assertThat(verdict.violation()).isEqualTo(SelectionViolation.NO_SEATS);
    }

    @Test
    void nineUnitsAreTooManyEvenWhenCountsMatch() {
        List<SelectedSeat> seats = new ArrayList<>();
        for (int number = 1; number <= 9; number++) {
            seats.add(new SelectedSeat(number, "A", number, SeatType.SINGLE));
        }
        SelectionVerdict verdict = SeatSelection.validate(seats, new TicketCounts(9, 0, 0));
        assertThat(verdict.violation()).isEqualTo(SelectionViolation.TOO_MANY_UNITS);
        assertThat(verdict.units()).isEqualTo(9);
    }

    @Test
    void singleAndCoupleCountsMustMatchTheSeats() {
        List<SelectedSeat> seats = List.of(new SelectedSeat(1, "A", 1, SeatType.SINGLE));
        SelectionVerdict verdict = SeatSelection.validate(seats, new TicketCounts(0, 0, 0));
        assertThat(verdict.violation()).isEqualTo(SelectionViolation.TICKET_COUNT_MISMATCH);
    }

    @Test
    void oneStudentIsTheEarlierSingleSeat() {
        List<SelectedSeat> seats = List.of(
                new SelectedSeat(1, "C", 4, SeatType.SINGLE),
                new SelectedSeat(2, "C", 3, SeatType.SINGLE),
                new SelectedSeat(3, "K", 2, SeatType.COUPLE));
        List<AssignedTicket> assigned = SeatSelection.assign(seats, new TicketCounts(1, 1, 1));
        assertThat(assigned).extracting(AssignedTicket::seatNumber, AssignedTicket::ticketType)
                .containsExactly(
                        org.assertj.core.groups.Tuple.tuple(3, TicketType.STUDENT),
                        org.assertj.core.groups.Tuple.tuple(4, TicketType.ADULT),
                        org.assertj.core.groups.Tuple.tuple(2, TicketType.COUPLE));
    }

    @Test
    void invalidSelectionCannotBeAssigned() {
        assertThatThrownBy(() -> SeatSelection.assign(List.of(), new TicketCounts(0, 0, 0)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage(SelectionViolation.NO_SEATS.name());
    }

    @Test
    void negativeTicketCountsAreRejected() {
        assertThatThrownBy(() -> new TicketCounts(-1, 0, 0)).isInstanceOf(IllegalArgumentException.class);
    }

    static Stream<Arguments> assignmentCases() throws Exception {
        JsonNode cases = SharedFixtures.readTree("pricing-cases.json").get("ticketAssignmentCases");
        List<Arguments> arguments = new ArrayList<>();
        for (JsonNode item : cases) {
            arguments.add(Arguments.of(item.get("id").asText(), item));
        }
        return arguments.stream();
    }

    private static TicketCounts counts(JsonNode quantities) {
        return new TicketCounts(
                quantities.get("adult").asInt(), quantities.get("student").asInt(), quantities.get("couple").asInt());
    }

    private static SelectedSeat parse(long id, String label, SeatType type) {
        int split = 0;
        while (split < label.length() && Character.isLetter(label.charAt(split))) {
            split++;
        }
        return new SelectedSeat(id, label.substring(0, split), Integer.parseInt(label.substring(split)), type);
    }
}

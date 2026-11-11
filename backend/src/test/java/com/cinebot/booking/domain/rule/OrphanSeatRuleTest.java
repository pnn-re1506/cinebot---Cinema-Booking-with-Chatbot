package com.cinebot.booking.domain.rule;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

import com.cinebot.common.domain.SeatType;
import com.cinebot.support.SharedFixtures;
import com.fasterxml.jackson.databind.JsonNode;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class OrphanSeatRuleTest {

    @ParameterizedTest(name = "{0}")
    @MethodSource("cases")
    void evaluatesFixture(String id, JsonNode testCase) {
        OrphanResult result = evaluate(testCase);
        JsonNode expected = testCase.get("expected");
        assertThat(result.valid()).isEqualTo(expected.get("valid").asBoolean());
        List<String> actual = result.orphanSeats().stream()
                .map(orphan -> orphan.row() + ":" + orphan.seat())
                .toList();
        List<String> expectedSeats = new ArrayList<>();
        for (JsonNode orphan : expected.get("orphanSeats")) {
            expectedSeats.add(orphan.get("row").asText() + ":" + orphan.get("seat").asInt());
        }
        assertThat(actual).containsExactlyElementsOf(expectedSeats);
    }

    @Test
    void blockedAndHeldSeatsCountAsUnavailable() {
        SeatRow row = new SeatRow("A", SeatType.SINGLE, List.of(
                new RowSeat(1, 1, SeatAvailability.HELD_BY_OTHER),
                new RowSeat(2, 2, SeatAvailability.AVAILABLE),
                new RowSeat(3, 3, SeatAvailability.AVAILABLE),
                new RowSeat(4, 4, SeatAvailability.AVAILABLE),
                new RowSeat(5, 5, SeatAvailability.BLOCKED)));
        OrphanResult result = OrphanSeatRule.evaluate(List.of(row), List.of(3L));
        assertThat(result.valid()).isFalse();
        assertThat(result.orphanSeats()).extracting(OrphanSeat::row, OrphanSeat::seat)
                .containsExactly(tuple("A", 2), tuple("A", 4));
    }

    @Test
    void orphansAreSortedByRowThenSeatEvenWhenRowsArriveOutOfOrder() {
        SeatRow rowB = row("B", "_SS_");
        SeatRow rowA = row("A", "_SS_");
        OrphanResult result = OrphanSeatRule.evaluate(List.of(rowB, rowA), List.of(2L, 3L, 12L, 13L));
        assertThat(result.orphanSeats()).extracting(OrphanSeat::row, OrphanSeat::seat)
                .containsExactly(tuple("A", 1), tuple("A", 4), tuple("B", 1), tuple("B", 4));
    }

    @Test
    void selectingAnUnavailableSeatIsRejected() {
        SeatRow row = new SeatRow("A", SeatType.SINGLE, List.of(new RowSeat(1, 1, SeatAvailability.SOLD)));
        assertThatThrownBy(() -> OrphanSeatRule.evaluate(List.of(row), List.of(1L)))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void unknownSelectedSeatIsRejected() {
        SeatRow row = row("A", "___");
        assertThatThrownBy(() -> OrphanSeatRule.evaluate(List.of(row), List.of(99L)))
                .isInstanceOf(IllegalArgumentException.class);
    }

    static Stream<Arguments> cases() throws Exception {
        JsonNode cases = SharedFixtures.readTree("orphan-rule-cases.json").get("cases");
        return stream(cases);
    }

    private static OrphanResult evaluate(JsonNode testCase) {
        List<SeatRow> rows = new ArrayList<>();
        List<Long> selected = new ArrayList<>();
        long nextId = 1;
        for (JsonNode row : testCase.get("rows")) {
            String state = row.get("state").asText();
            List<RowSeat> seats = new ArrayList<>();
            for (int index = 0; index < state.length(); index++) {
                char mark = state.charAt(index);
                long seatId = nextId++;
                if (mark == 'S') {
                    selected.add(seatId);
                }
                SeatAvailability availability = mark == 'X' ? SeatAvailability.SOLD : SeatAvailability.AVAILABLE;
                seats.add(new RowSeat(seatId, index + 1, availability));
            }
            rows.add(new SeatRow(row.get("label").asText(), SeatType.valueOf(row.get("type").asText()), seats));
        }
        return OrphanSeatRule.evaluate(rows, selected);
    }

    private static SeatRow row(String label, String state) {
        List<RowSeat> seats = new ArrayList<>();
        long base = label.equals("A") ? 10 : 0;
        for (int index = 0; index < state.length(); index++) {
            char mark = state.charAt(index);
            seats.add(new RowSeat(base + index + 1, index + 1, mark == 'X' ? SeatAvailability.SOLD : SeatAvailability.AVAILABLE));
        }
        return new SeatRow(label, SeatType.SINGLE, seats);
    }

    private static Stream<Arguments> stream(JsonNode cases) {
        List<Arguments> arguments = new ArrayList<>();
        for (JsonNode item : cases) {
            arguments.add(Arguments.of(item.get("id").asText(), item));
        }
        return arguments.stream();
    }
}

package com.cinebot.booking.infra.occupancy;

import com.cinebot.cinema.application.LayoutRow;
import com.cinebot.cinema.application.LayoutSeat;
import com.cinebot.cinema.application.RoomLayout;
import com.cinebot.common.domain.SeatType;
import com.cinebot.support.SharedFixtures;
import com.fasterxml.jackson.databind.JsonNode;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

/** Test-only BR-08 checker. Semantics follow {@code shared/fixtures/orphan-rule-cases.json}. */
public final class OrphanRuleChecker {

    private OrphanRuleChecker() {
    }

    public record Orphan(String row, int seat) {
    }

    public record RowState(String label, SeatType type, String state) {
    }

    public static List<Orphan> orphans(List<RowState> rows) {
        List<Orphan> found = new ArrayList<>();
        for (RowState row : rows) {
            if (row.type() != SeatType.SINGLE) {
                continue;
            }
            found.addAll(orphansInRow(row.label(), row.state()));
        }
        found.sort(Comparator.comparing(Orphan::row).thenComparingInt(Orphan::seat));
        return found;
    }

    public static List<RowState> fromLayout(RoomLayout layout, Set<Long> selected) {
        List<RowState> rows = new ArrayList<>();
        for (LayoutRow row : layout.rows()) {
            List<LayoutSeat> seats = row.seats().stream()
                    .sorted(Comparator.comparingInt(LayoutSeat::number).thenComparingInt(LayoutSeat::col))
                    .toList();
            StringBuilder state = new StringBuilder(seats.size());
            for (LayoutSeat seat : seats) {
                if (!seat.active()) {
                    state.append('X');
                } else if (selected.contains(seat.id())) {
                    state.append('S');
                } else {
                    state.append('_');
                }
            }
            rows.add(new RowState(row.label(), row.seatType(), state.toString()));
        }
        return rows;
    }

    public static JsonNode fixtureCases() throws IOException {
        return SharedFixtures.readTree("orphan-rule-cases.json").get("cases");
    }

    private static List<Orphan> orphansInRow(String label, String state) {
        int length = state.length();
        boolean[] unavailable = new boolean[length];
        boolean[] selected = new boolean[length];
        boolean[] after = new boolean[length];
        for (int i = 0; i < length; i++) {
            char mark = state.charAt(i);
            unavailable[i] = mark == 'X';
            selected[i] = mark == 'S';
            after[i] = unavailable[i] || selected[i];
        }
        List<Orphan> orphans = new ArrayList<>();
        for (int i = 0; i < length; i++) {
            if (after[i]) {
                continue;
            }
            boolean leftClosed = i == 0 || after[i - 1];
            boolean rightClosed = i == length - 1 || after[i + 1];
            if (!leftClosed || !rightClosed) {
                continue;
            }
            boolean neighbourSelected = (i > 0 && selected[i - 1]) || (i + 1 < length && selected[i + 1]);
            if (!neighbourSelected || allowedByException(i, unavailable, selected)) {
                continue;
            }
            orphans.add(new Orphan(label, i + 1));
        }
        return orphans;
    }

    private static boolean allowedByException(int orphanIndex, boolean[] unavailable, boolean[] selected) {
        int start = orphanIndex;
        while (start > 0 && !unavailable[start - 1]) {
            start--;
        }
        int end = orphanIndex;
        while (end + 1 < unavailable.length && !unavailable[end + 1]) {
            end++;
        }
        int firstSelected = -1;
        int lastSelected = -1;
        int selectedCount = 0;
        for (int i = start; i <= end; i++) {
            if (i == orphanIndex) {
                continue;
            }
            if (!selected[i]) {
                return false;
            }
            selectedCount++;
            if (firstSelected < 0) {
                firstSelected = i;
            }
            lastSelected = i;
        }
        int runLength = end - start + 1;
        if (selectedCount != runLength - 1 || firstSelected < 0) {
            return false;
        }
        return lastSelected - firstSelected + 1 == selectedCount;
    }
}

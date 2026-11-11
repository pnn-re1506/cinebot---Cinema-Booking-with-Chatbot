package com.cinebot.booking.domain.rule;

import com.cinebot.common.domain.SeatType;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Orphan-seat rule (BR-08). Pure Java: no Spring and no I/O. The rule is never re-implemented in Lua (ER-10).
 *
 * <p>Pass each row's seats from left to right. {@code selectedSeatIds} is the candidate selection and every id must
 * refer to an {@link SeatAvailability#AVAILABLE} seat in {@code rows}. {@code SOLD}, {@code HELD_BY_OTHER} and
 * {@code BLOCKED} are unavailable. Couple rows are ignored. Listed orphans are those this selection created, sorted
 * by row label then seat number. Pre-existing orphans and the nearly-full contiguous exception are omitted.
 */
public final class OrphanSeatRule {

    private OrphanSeatRule() {
    }

    public static OrphanResult evaluate(List<SeatRow> rows, Collection<Long> selectedSeatIds) {
        Objects.requireNonNull(rows, "rows");
        Objects.requireNonNull(selectedSeatIds, "selectedSeatIds");
        Set<Long> selected = uniqueSelection(selectedSeatIds);
        Map<Long, RowSeat> byId = index(rows);
        for (Long seatId : selected) {
            RowSeat seat = byId.get(seatId);
            if (seat == null) {
                throw new IllegalArgumentException("selected seat is not in the rows");
            }
            if (seat.availability() != SeatAvailability.AVAILABLE) {
                throw new IllegalArgumentException("selected seat is not available");
            }
        }
        List<OrphanSeat> orphans = new ArrayList<>();
        for (SeatRow row : rows) {
            if (row.type() != SeatType.SINGLE) {
                continue;
            }
            orphans.addAll(blockingOrphans(row, selected));
        }
        orphans.sort(Comparator.comparing(OrphanSeat::row).thenComparingInt(OrphanSeat::seat));
        return new OrphanResult(orphans);
    }

    private static Set<Long> uniqueSelection(Collection<Long> selectedSeatIds) {
        Set<Long> selected = new HashSet<>();
        for (Long seatId : selectedSeatIds) {
            Objects.requireNonNull(seatId, "seatId");
            if (!selected.add(seatId)) {
                throw new IllegalArgumentException("duplicate selected seat");
            }
        }
        return selected;
    }

    private static Map<Long, RowSeat> index(List<SeatRow> rows) {
        Map<Long, RowSeat> byId = new HashMap<>();
        for (SeatRow row : rows) {
            for (RowSeat seat : row.seats()) {
                if (byId.put(seat.seatId(), seat) != null) {
                    throw new IllegalArgumentException("duplicate seat id");
                }
            }
        }
        return byId;
    }

    private static List<OrphanSeat> blockingOrphans(SeatRow row, Set<Long> selected) {
        List<RowSeat> seats = row.seats();
        int count = seats.size();
        boolean[] unavailable = new boolean[count];
        boolean[] chosen = new boolean[count];
        for (int index = 0; index < count; index++) {
            RowSeat seat = seats.get(index);
            chosen[index] = selected.contains(seat.seatId());
            unavailable[index] = seat.availability().unavailable();
        }
        List<OrphanSeat> found = new ArrayList<>();
        int index = 0;
        while (index < count) {
            if (unavailable[index] || chosen[index]) {
                index++;
                continue;
            }
            int start = index;
            while (index < count && !unavailable[index] && !chosen[index]) {
                index++;
            }
            if (index - start != 1 || !blocks(unavailable, chosen, start)) {
                continue;
            }
            RowSeat seat = seats.get(start);
            found.add(new OrphanSeat(row.label(), seat.seatNumber(), seat.seatId()));
        }
        return found;
    }

    private static boolean blocks(boolean[] unavailable, boolean[] chosen, int orphanIndex) {
        return touchesSelection(chosen, orphanIndex) && !allowedByException(unavailable, chosen, orphanIndex);
    }

    private static boolean touchesSelection(boolean[] chosen, int index) {
        boolean leftSelected = index > 0 && chosen[index - 1];
        boolean rightSelected = index + 1 < chosen.length && chosen[index + 1];
        return leftSelected || rightSelected;
    }

    /**
     * A pre-selection empty run may be left with exactly one seat when the seats taken from that run are contiguous,
     * which means the remaining seat is at either end of the run.
     */
    private static boolean allowedByException(boolean[] unavailable, boolean[] chosen, int orphanIndex) {
        int left = orphanIndex;
        while (left > 0 && !unavailable[left - 1]) {
            left--;
        }
        int right = orphanIndex;
        while (right + 1 < unavailable.length && !unavailable[right + 1]) {
            right++;
        }
        int remaining = 0;
        for (int index = left; index <= right; index++) {
            if (!chosen[index]) {
                remaining++;
            }
        }
        return remaining == 1 && (orphanIndex == left || orphanIndex == right);
    }
}

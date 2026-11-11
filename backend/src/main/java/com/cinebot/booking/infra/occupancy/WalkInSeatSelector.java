package com.cinebot.booking.infra.occupancy;

import com.cinebot.cinema.application.LayoutRow;
import com.cinebot.cinema.application.LayoutSeat;
import com.cinebot.cinema.application.RoomLayout;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Random;

/**
 * Picks about {@code percent}% of the active seat units without creating an orphan (BR-08).
 * Every taken seat is a prefix or a suffix of a run of active seats, so a single empty seat is never trapped
 * between selected neighbours. Couple rows are included; the orphan rule does not apply to them (BR-08).
 */
public final class WalkInSeatSelector {

    private WalkInSeatSelector() {
    }

    public static List<LayoutSeat> select(RoomLayout layout, int percent, long seed) {
        List<List<LayoutSeat>> runs = activeRuns(layout);
        int active = runs.stream().mapToInt(List::size).sum();
        int target = targetCount(active, percent);
        if (target == 0 || runs.isEmpty()) {
            return List.of();
        }
        Random random = new Random(seed);
        boolean fromLeft = random.nextBoolean();
        int rotation = random.nextInt(runs.size());
        List<LayoutSeat> chosen = new ArrayList<>(target);
        int remaining = target;
        for (int i = 0; i < runs.size() && remaining > 0; i++) {
            List<LayoutSeat> run = runs.get(Math.floorMod(i + rotation, runs.size()));
            int take = Math.min(remaining, run.size());
            if (fromLeft) {
                chosen.addAll(run.subList(0, take));
            } else {
                chosen.addAll(run.subList(run.size() - take, run.size()));
            }
            remaining -= take;
        }
        return List.copyOf(chosen);
    }

    public static int targetCount(int activeUnits, int percent) {
        if (activeUnits <= 0 || percent <= 0) {
            return 0;
        }
        int capped = Math.min(percent, 100);
        int target = (int) Math.round(activeUnits * (capped / 100.0));
        return Math.min(activeUnits, Math.max(0, target));
    }

    private static List<List<LayoutSeat>> activeRuns(RoomLayout layout) {
        List<List<LayoutSeat>> runs = new ArrayList<>();
        for (LayoutRow row : layout.rows()) {
            List<LayoutSeat> ordered = row.seats().stream()
                    .sorted(Comparator.comparingInt(LayoutSeat::number).thenComparingInt(LayoutSeat::col))
                    .toList();
            List<LayoutSeat> current = new ArrayList<>();
            for (LayoutSeat seat : ordered) {
                if (!seat.active()) {
                    if (!current.isEmpty()) {
                        runs.add(List.copyOf(current));
                        current = new ArrayList<>();
                    }
                    continue;
                }
                current.add(seat);
            }
            if (!current.isEmpty()) {
                runs.add(List.copyOf(current));
            }
        }
        return runs;
    }
}

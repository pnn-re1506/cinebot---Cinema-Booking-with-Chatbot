package com.cinebot.schedule;

import com.cinebot.booking.application.ClaimResult;
import com.cinebot.booking.application.CommitResult;
import com.cinebot.booking.application.InventorySnapshot;
import com.cinebot.booking.application.SeatInventory;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

/** Stand-in for held counts. Other inventory operations are not part of schedule. */
public final class FakeSeatInventory implements SeatInventory {

    private final Map<Long, Long> held = new ConcurrentHashMap<>();

    public void clear() {
        held.clear();
    }

    public void hold(long showtimeId, long count) {
        held.put(showtimeId, count);
    }

    @Override
    public void ensureSoldLoaded(long showtimeId, Supplier<Set<Long>> soldFromDb, Instant expireAt) {
        throw new UnsupportedOperationException("not used");
    }

    @Override
    public InventorySnapshot snapshot(long showtimeId, Set<String> rows, Set<Long> seatIds) {
        throw new UnsupportedOperationException("not used");
    }

    @Override
    public CommitResult commitHold(
            long showtimeId,
            UUID bookingId,
            Map<Long, String> seatRows,
            Map<String, Long> expectedVersions,
            Duration ttl) {
        throw new UnsupportedOperationException("not used");
    }

    @Override
    public int releaseHold(long showtimeId, UUID bookingId, Map<Long, String> seatRows) {
        throw new UnsupportedOperationException("not used");
    }

    @Override
    public boolean extendHold(long showtimeId, UUID bookingId, Set<Long> seatIds, Duration ttl) {
        throw new UnsupportedOperationException("not used");
    }

    @Override
    public ClaimResult claimForSale(long showtimeId, UUID bookingId, Set<Long> seatIds, Duration ttl) {
        throw new UnsupportedOperationException("not used");
    }

    @Override
    public void markSold(long showtimeId, UUID bookingId, Map<Long, String> seatRows) {
        throw new UnsupportedOperationException("not used");
    }

    @Override
    public long heldCount(long showtimeId) {
        return held.getOrDefault(showtimeId, 0L);
    }

    @Override
    public void invalidateSold(long showtimeId) {
        throw new UnsupportedOperationException("not used");
    }
}

package com.cinebot.cinema.application;

import com.cinebot.cinema.infra.RoomEntity;
import com.cinebot.cinema.infra.RoomRepository;
import com.cinebot.cinema.infra.SeatEntity;
import com.cinebot.cinema.infra.SeatRepository;
import com.cinebot.common.domain.SeatType;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Loads room geometry from PostgreSQL and keeps it in memory. Layouts change only through admin later. */
@Service
public class JpaRoomLayoutService implements RoomLayoutService {

    private final RoomRepository rooms;
    private final SeatRepository seats;
    private final ConcurrentHashMap<Long, RoomLayout> cache = new ConcurrentHashMap<>();

    public JpaRoomLayoutService(RoomRepository rooms, SeatRepository seats) {
        this.rooms = rooms;
        this.seats = seats;
    }

    @Override
    @Transactional(readOnly = true)
    public RoomLayout getLayout(long roomId) {
        RoomLayout cached = cache.get(roomId);
        if (cached != null) {
            return cached;
        }
        RoomLayout loaded = load(roomId);
        cache.put(roomId, loaded);
        return loaded;
    }

    private RoomLayout load(long roomId) {
        RoomEntity room = rooms.findById(roomId).orElseThrow(() -> new IllegalArgumentException("room " + roomId));
        Map<String, List<SeatEntity>> byRow = new LinkedHashMap<>();
        for (SeatEntity seat : seats.findByRoomIdOrderByRowLabelAscSeatNumberAsc(roomId)) {
            byRow.computeIfAbsent(seat.getRowLabel(), label -> new ArrayList<>()).add(seat);
        }
        int columns = 0;
        List<LayoutRow> rows = new ArrayList<>(byRow.size());
        for (Map.Entry<String, List<SeatEntity>> entry : byRow.entrySet()) {
            List<LayoutSeat> layoutSeats = new ArrayList<>(entry.getValue().size());
            SeatType rowType = entry.getValue().get(0).getSeatType();
            for (SeatEntity seat : entry.getValue()) {
                int span = seat.getSeatType() == SeatType.COUPLE ? 2 : 1;
                columns = Math.max(columns, seat.getColIndex() + span);
                layoutSeats.add(new LayoutSeat(
                        seat.getId(),
                        seat.getRowLabel() + seat.getSeatNumber(),
                        seat.getSeatNumber(),
                        seat.getColIndex(),
                        seat.getSeatType(),
                        seat.isActive()));
            }
            rows.add(new LayoutRow(entry.getKey(), rowType, List.copyOf(layoutSeats)));
        }
        return new RoomLayout(roomId, room.getName(), room.getCleanupMinutes(), columns, List.copyOf(rows));
    }
}

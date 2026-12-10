package com.cinebot.cinema.application;

import com.cinebot.cinema.api.CinemaResponse;
import com.cinebot.cinema.api.CinemaRoomResponse;
import com.cinebot.cinema.infra.CinemaEntity;
import com.cinebot.cinema.infra.CinemaRedisCache;
import com.cinebot.cinema.infra.CinemaRepository;
import com.cinebot.cinema.infra.RoomEntity;
import com.cinebot.cinema.infra.RoomRepository;
import com.cinebot.cinema.infra.SeatEntity;
import com.cinebot.cinema.infra.SeatRepository;
import com.cinebot.common.CinebotProperties;
import com.cinebot.common.domain.SeatType;
import com.cinebot.common.error.ApiException;
import com.cinebot.common.error.ErrorCode;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Public cinema read. The VIP-free payload is cached; {@code demoMode} comes from configuration. */
@Service
public class CinemaQueryService {

    private final CinemaRepository cinemas;
    private final RoomRepository rooms;
    private final SeatRepository seats;
    private final CinemaRedisCache cache;
    private final CinebotProperties properties;

    public CinemaQueryService(
            CinemaRepository cinemas,
            RoomRepository rooms,
            SeatRepository seats,
            CinemaRedisCache cache,
            CinebotProperties properties) {
        this.cinemas = cinemas;
        this.rooms = rooms;
        this.seats = seats;
        this.cache = cache;
        this.properties = properties;
    }

    @Transactional(readOnly = true)
    public CinemaResponse get() {
        Optional<CinemaResponse> cached = cache.read(CinemaResponse.class);
        if (cached.isPresent()) {
            return cached.get();
        }
        CinemaResponse loaded = load();
        cache.write(loaded);
        return loaded;
    }

    private CinemaResponse load() {
        CinemaEntity cinema = cinemas.findFirstBySeedTrueOrderByIdAsc()
                .or(cinemas::findFirstByOrderByIdAsc)
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND, null));
        List<RoomEntity> roomRows = rooms.findByCinemaIdAndActiveTrueOrderByIdAsc(cinema.getId());
        Map<Long, int[]> counts = seatCounts(roomRows);
        List<CinemaRoomResponse> roomResponses = new ArrayList<>(roomRows.size());
        for (RoomEntity room : roomRows) {
            int[] count = counts.getOrDefault(room.getId(), new int[2]);
            int single = count[0];
            int couple = count[1];
            roomResponses.add(new CinemaRoomResponse(
                    room.getId(), room.getName(), single, couple, single + 2 * couple));
        }
        return new CinemaResponse(
                cinema.getName(),
                cinema.getAddress(),
                cinema.getPhone(),
                cinema.getTimezone(),
                cinema.getOpeningHours(),
                cinema.getMapUrl(),
                properties.demoMode(),
                List.copyOf(roomResponses));
    }

    private Map<Long, int[]> seatCounts(List<RoomEntity> roomRows) {
        if (roomRows.isEmpty()) {
            return Map.of();
        }
        List<Long> ids = roomRows.stream().map(RoomEntity::getId).toList();
        Map<Long, int[]> counts = new HashMap<>();
        for (SeatEntity seat : seats.findByRoomIdIn(ids)) {
            int[] count = counts.computeIfAbsent(seat.getRoomId(), id -> new int[2]);
            if (seat.getSeatType() == SeatType.COUPLE) {
                count[1]++;
            } else {
                count[0]++;
            }
        }
        return counts;
    }
}

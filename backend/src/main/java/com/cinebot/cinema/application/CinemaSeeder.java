package com.cinebot.cinema.application;

import com.cinebot.cinema.domain.GeneratedLayout;
import com.cinebot.cinema.domain.GeneratedRow;
import com.cinebot.cinema.domain.GeneratedSeat;
import com.cinebot.cinema.domain.RoomLayoutGenerator;
import com.cinebot.cinema.domain.RoomLayoutSpec;
import com.cinebot.cinema.infra.CinemaEntity;
import com.cinebot.cinema.infra.CinemaRepository;
import com.cinebot.cinema.infra.RoomEntity;
import com.cinebot.cinema.infra.RoomRepository;
import com.cinebot.cinema.infra.SeatEntity;
import com.cinebot.cinema.infra.SeatRepository;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;

/** Inserts the cinema, its rooms and generated seats when the natural key is absent. */
@Service
public class CinemaSeeder {

    private final CinemaRepository cinemas;
    private final RoomRepository rooms;
    private final SeatRepository seats;

    public CinemaSeeder(CinemaRepository cinemas, RoomRepository rooms, SeatRepository seats) {
        this.cinemas = cinemas;
        this.rooms = rooms;
        this.seats = seats;
    }

    public void seed(CinemaSeed cinema, List<RoomSeed> roomSeeds) {
        if (cinema == null || cinema.name() == null || cinema.name().isBlank()) {
            throw new IllegalStateException("cinema");
        }
        CinemaEntity saved = cinemas.findByName(cinema.name()).orElseGet(() -> cinemas.saveAndFlush(new CinemaEntity(
                cinema.name(),
                cinema.address(),
                cinema.phone(),
                cinema.timezone(),
                cinema.openingHours(),
                cinema.mapUrl(),
                true)));
        if (roomSeeds == null) {
            throw new IllegalStateException("rooms");
        }
        for (RoomSeed roomSeed : roomSeeds) {
            seedRoom(saved.getId(), roomSeed);
        }
    }

    private void seedRoom(long cinemaId, RoomSeed roomSeed) {
        if (roomSeed.name() == null || roomSeed.name().isBlank()) {
            throw new IllegalStateException("room");
        }
        Optional<RoomEntity> existing = existingRoom(roomSeed.name());
        if (existing.isPresent()) {
            RoomEntity room = existing.get();
            if (room.isSeed() && seats.countByRoomId(room.getId()) == 0) {
                insertSeats(room.getId(), roomSeed);
            }
            return;
        }
        RoomEntity room = rooms.saveAndFlush(
                new RoomEntity(cinemaId, roomSeed.name(), roomSeed.cleanupMinutes(), true, true));
        insertSeats(room.getId(), roomSeed);
    }

    private Optional<RoomEntity> existingRoom(String name) {
        List<RoomEntity> found = rooms.findByName(name);
        for (RoomEntity room : found) {
            if (room.isSeed()) {
                return Optional.of(room);
            }
        }
        if (found.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(found.get(0));
    }

    private void insertSeats(long roomId, RoomSeed roomSeed) {
        GeneratedLayout layout = RoomLayoutGenerator.generate(new RoomLayoutSpec(
                roomSeed.singleRowCount(), roomSeed.seatsPerSingleRow(), roomSeed.coupleSeats()));
        List<SeatEntity> rows = new ArrayList<>(layout.seatCount());
        for (GeneratedRow row : layout.rows()) {
            for (GeneratedSeat seat : row.seats()) {
                rows.add(new SeatEntity(roomId, row.label(), seat.number(), seat.col(), seat.seatType(), true));
            }
        }
        seats.saveAll(rows);
    }
}

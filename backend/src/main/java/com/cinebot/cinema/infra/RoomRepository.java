package com.cinebot.cinema.infra;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RoomRepository extends JpaRepository<RoomEntity, Long> {

    List<RoomEntity> findByName(String name);

    List<RoomEntity> findByCinemaIdAndActiveTrueOrderByIdAsc(long cinemaId);
}

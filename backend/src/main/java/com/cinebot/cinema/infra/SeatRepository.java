package com.cinebot.cinema.infra;

import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SeatRepository extends JpaRepository<SeatEntity, Long> {

    List<SeatEntity> findByRoomIdOrderByRowLabelAscSeatNumberAsc(long roomId);

    List<SeatEntity> findByRoomIdIn(Collection<Long> roomIds);

    long countByRoomId(long roomId);
}

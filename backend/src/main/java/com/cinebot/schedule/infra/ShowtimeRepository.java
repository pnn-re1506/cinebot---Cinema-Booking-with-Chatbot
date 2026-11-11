package com.cinebot.schedule.infra;

import com.cinebot.common.domain.ShowtimeStatus;
import java.time.Instant;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ShowtimeRepository extends JpaRepository<ShowtimeEntity, Long> {

    boolean existsByRoomIdAndStartsAt(long roomId, Instant startsAt);

    @Query("""
            SELECT s FROM ShowtimeEntity s
            WHERE s.movieId = :movieId
              AND s.status = :status
              AND s.startsAt > :after
              AND s.startsAt < :before
            ORDER BY s.startsAt ASC, s.roomId ASC, s.id ASC
            """)
    List<ShowtimeEntity> findListed(
            @Param("movieId") long movieId,
            @Param("status") ShowtimeStatus status,
            @Param("after") Instant after,
            @Param("before") Instant before);
}

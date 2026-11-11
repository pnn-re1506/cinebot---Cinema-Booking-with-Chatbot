package com.cinebot.schedule.infra;

import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ShowtimeTemplateRepository extends JpaRepository<ShowtimeTemplateEntity, Long> {

    List<ShowtimeTemplateEntity> findByActiveTrue();

    Optional<ShowtimeTemplateEntity> findByMovieIdAndRoomIdAndStartTime(long movieId, long roomId, LocalTime startTime);
}

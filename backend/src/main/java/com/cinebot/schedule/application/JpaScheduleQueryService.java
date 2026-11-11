package com.cinebot.schedule.application;

import com.cinebot.common.domain.ShowtimeStatus;
import com.cinebot.schedule.infra.ShowtimeEntity;
import com.cinebot.schedule.infra.ShowtimeRepository;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class JpaScheduleQueryService implements ScheduleQueryService {

    private final ShowtimeRepository showtimes;

    public JpaScheduleQueryService(ShowtimeRepository showtimes) {
        this.showtimes = showtimes;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ShowtimeInfo> findShowtime(long showtimeId) {
        return showtimes.findById(showtimeId).map(JpaScheduleQueryService::toInfo);
    }

    private static ShowtimeInfo toInfo(ShowtimeEntity showtime) {
        return new ShowtimeInfo(
                showtime.getId(),
                showtime.getMovieId(),
                showtime.getRoomId(),
                showtime.getStartsAt(),
                showtime.getEndsAt(),
                showtime.getStatus() == null ? ShowtimeStatus.SCHEDULED : showtime.getStatus());
    }
}

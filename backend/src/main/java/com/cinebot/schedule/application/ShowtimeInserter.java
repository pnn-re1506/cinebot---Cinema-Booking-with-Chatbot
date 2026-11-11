package com.cinebot.schedule.application;

import com.cinebot.common.domain.ShowtimeStatus;
import com.cinebot.schedule.domain.ShowtimeSource;
import com.cinebot.schedule.infra.ShowtimeEntity;
import com.cinebot.schedule.infra.ShowtimeRepository;
import java.time.Instant;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** Inserts one generated showtime and its walk-in sale. A conflict rolls this transaction back only. */
@Service
public class ShowtimeInserter {

    private final ShowtimeRepository showtimes;
    private final ShowtimeOccupancy occupancy;

    public ShowtimeInserter(ShowtimeRepository showtimes, ShowtimeOccupancy occupancy) {
        this.showtimes = showtimes;
        this.occupancy = occupancy;
    }

    /**
     * @return false when this room already has a showtime at {@code startsAt}
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public boolean insert(
            long movieId,
            long roomId,
            Instant startsAt,
            Instant endsAt,
            Instant blockedUntil,
            Long templateId,
            int percent,
            long seed) {
        if (showtimes.existsByRoomIdAndStartsAt(roomId, startsAt)) {
            return false;
        }
        ShowtimeEntity saved = showtimes.saveAndFlush(new ShowtimeEntity(
                movieId,
                roomId,
                startsAt,
                endsAt,
                blockedUntil,
                ShowtimeStatus.SCHEDULED,
                ShowtimeSource.TEMPLATE,
                templateId));
        occupancy.simulateWalkIn(saved.getId(), roomId, percent, seed);
        return true;
    }
}

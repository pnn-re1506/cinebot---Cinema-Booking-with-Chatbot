package com.cinebot.schedule.application;

import com.cinebot.common.time.CinemaTime;
import java.time.LocalDate;
import org.springframework.stereotype.Component;

/**
 * First catalogue request of a cinema-local day generates the window when that day has not been generated yet
 * (BR-25, ARCHITECTURE §8.4). Hosts that sleep through 00:05 still catch up.
 */
@Component
public class RollingWindowGuard {

    private final CinemaTime cinemaTime;
    private final WindowDayMarker marker;
    private final RollingShowtimeJob job;

    public RollingWindowGuard(CinemaTime cinemaTime, WindowDayMarker marker, RollingShowtimeJob job) {
        this.cinemaTime = cinemaTime;
        this.marker = marker;
        this.job = job;
    }

    public void ensure() {
        LocalDate today = cinemaTime.today();
        if (today.equals(marker.current())) {
            return;
        }
        synchronized (marker) {
            if (today.equals(marker.current())) {
                return;
            }
            job.run();
        }
    }
}

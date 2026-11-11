package com.cinebot.schedule.application;

import com.cinebot.common.time.CinemaTime;
import com.cinebot.schedule.infra.ScheduleProperties;
import java.time.LocalDate;
import java.util.concurrent.atomic.AtomicReference;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Cinema-local date for which the rolling window has already been generated in this process. */
@Component
class WindowDayMarker {

    private final AtomicReference<LocalDate> generatedFor = new AtomicReference<>();

    LocalDate current() {
        return generatedFor.get();
    }

    void mark(LocalDate day) {
        generatedFor.set(day);
    }
}

/** Daily 00:05, startup, and the lazy guard all enter through {@link #run()} so ShedLock covers each. */
@Component
public class RollingShowtimeJob {

    private final RollingShowtimeGenerator generator;
    private final CinemaTime cinemaTime;
    private final WindowDayMarker marker;

    public RollingShowtimeJob(RollingShowtimeGenerator generator, CinemaTime cinemaTime, WindowDayMarker marker) {
        this.generator = generator;
        this.cinemaTime = cinemaTime;
        this.marker = marker;
    }

    @Scheduled(cron = "${cinebot.schedule.cron:" + ScheduleProperties.DEFAULT_CRON + "}", zone = "${cinebot.cinema-timezone:Asia/Ho_Chi_Minh}")
    @SchedulerLock(name = "RollingShowtimeJob", lockAtMostFor = "PT15M", lockAtLeastFor = "PT0S")
    public void run() {
        generator.generateWindow();
        marker.mark(cinemaTime.today());
    }
}

@Component
class RollingShowtimeStartup {

    private final RollingShowtimeJob job;

    RollingShowtimeStartup(RollingShowtimeJob job) {
        this.job = job;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void onReady() {
        job.run();
    }
}

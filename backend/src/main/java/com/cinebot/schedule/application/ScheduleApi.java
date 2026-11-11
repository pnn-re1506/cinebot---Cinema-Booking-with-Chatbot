package com.cinebot.schedule.application;

import com.cinebot.schedule.api.MovieShowtimesResponse;
import com.cinebot.schedule.api.ShowtimeDetailResponse;
import java.time.LocalDate;
import java.util.Locale;
import org.springframework.stereotype.Service;

/** Public showtime reads. Generation runs first so a host that slept through midnight still fills the window (BR-25). */
@Service
public class ScheduleApi {

    public static final int DEFAULT_DAYS = 7;

    private final RollingWindowGuard guard;
    private final ScheduleView view;

    public ScheduleApi(RollingWindowGuard guard, ScheduleView view) {
        this.guard = guard;
        this.view = view;
    }

    public MovieShowtimesResponse list(String slug, LocalDate from, int days) {
        guard.ensure();
        return view.list(slug, from, days);
    }

    public ShowtimeDetailResponse get(long showtimeId, Locale locale) {
        guard.ensure();
        return view.get(showtimeId, locale);
    }
}

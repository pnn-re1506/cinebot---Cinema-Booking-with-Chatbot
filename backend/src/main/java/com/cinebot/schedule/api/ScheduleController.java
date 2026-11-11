package com.cinebot.schedule.api;

import com.cinebot.schedule.application.ScheduleApi;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import java.time.LocalDate;
import java.util.Locale;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Public showtimes (contract {@code listMovieShowtimes}, {@code getShowtime}). */
@RestController
@Validated
public class ScheduleController {

    private final ScheduleApi scheduleApi;

    public ScheduleController(ScheduleApi scheduleApi) {
        this.scheduleApi = scheduleApi;
    }

    @GetMapping("/api/movies/{slug}/showtimes")
    public MovieShowtimesResponse list(
            @PathVariable @Pattern(regexp = "^[a-z0-9]+(-[a-z0-9]+)*$") String slug,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @Min(1) @Max(7) Integer days) {
        int resolvedDays = days == null ? ScheduleApi.DEFAULT_DAYS : days;
        return scheduleApi.list(slug, from, resolvedDays);
    }

    @GetMapping("/api/showtimes/{showtimeId}")
    public ShowtimeDetailResponse get(@PathVariable long showtimeId, Locale locale) {
        return scheduleApi.get(showtimeId, locale);
    }
}

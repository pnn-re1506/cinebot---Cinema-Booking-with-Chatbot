package com.cinebot.schedule.api;

import com.cinebot.common.domain.AgeRating;
import com.cinebot.common.domain.DayType;
import com.cinebot.common.domain.ShowtimeStatus;
import com.cinebot.schedule.domain.ShowtimeAvailability;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public record MovieShowtimesResponse(String movieSlug, LocalDate from, List<ShowtimeDayResponse> days) {
}

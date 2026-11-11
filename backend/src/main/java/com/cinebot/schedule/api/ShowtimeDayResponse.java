package com.cinebot.schedule.api;

import java.time.LocalDate;
import java.util.List;

public record ShowtimeDayResponse(LocalDate date, List<ShowtimeSlotResponse> showtimes) {
}

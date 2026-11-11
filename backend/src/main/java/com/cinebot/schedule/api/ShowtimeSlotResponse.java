package com.cinebot.schedule.api;

import com.cinebot.common.domain.DayType;
import com.cinebot.schedule.domain.ShowtimeAvailability;
import java.time.Instant;

public record ShowtimeSlotResponse(
        long id,
        Instant startsAt,
        Instant endsAt,
        RoomRef room,
        DayType dayType,
        int seatsLeft,
        int totalSeats,
        ShowtimeAvailability availability) {
}

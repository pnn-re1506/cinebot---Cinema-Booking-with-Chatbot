package com.cinebot.schedule.api;

import com.cinebot.common.domain.DayType;
import com.cinebot.common.domain.ShowtimeStatus;
import java.time.Instant;

public record ShowtimeDetailResponse(
        long id,
        ShowtimeStatus status,
        Instant startsAt,
        Instant endsAt,
        boolean salesOpen,
        DayType dayType,
        RoomRef room,
        MovieRef movie,
        TicketPrices prices,
        int holdMinutes,
        int maxSeatUnits) {
}

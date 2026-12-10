package com.cinebot.cinema.api;

import java.util.List;

public record CinemaResponse(
        String name,
        String address,
        String phone,
        String timezone,
        String openingHours,
        String mapUrl,
        boolean demoMode,
        List<CinemaRoomResponse> rooms) {
}

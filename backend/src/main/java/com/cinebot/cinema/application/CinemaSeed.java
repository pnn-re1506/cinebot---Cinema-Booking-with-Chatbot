package com.cinebot.cinema.application;

public record CinemaSeed(
        String name,
        String address,
        String phone,
        String timezone,
        String openingHours,
        String mapUrl) {
}

package com.cinebot.cinema.api;

public record CinemaRoomResponse(long id, String name, int singleSeats, int coupleSeats, int capacityPeople) {
}

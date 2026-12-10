package com.cinebot.cinema.application;

public record RoomSeed(String name, int cleanupMinutes, int singleRowCount, int seatsPerSingleRow, int coupleSeats) {
}

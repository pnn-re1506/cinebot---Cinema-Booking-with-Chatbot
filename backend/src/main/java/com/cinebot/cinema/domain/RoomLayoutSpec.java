package com.cinebot.cinema.domain;

/** Single-row count, seats in each single row, and couple seats in the back row (ARCHITECTURE §5.5). */
public record RoomLayoutSpec(int singleRowCount, int seatsPerSingleRow, int coupleSeats) {
}

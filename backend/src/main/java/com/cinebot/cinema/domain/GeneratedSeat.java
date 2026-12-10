package com.cinebot.cinema.domain;

import com.cinebot.common.domain.SeatType;

/** One seat before it has a database id. {@code col} is the 0-based grid column; a couple seat spans two. */
public record GeneratedSeat(String label, int number, int col, SeatType seatType) {
}

package com.cinebot.pricing.domain;

import com.cinebot.common.domain.DayType;

/** Unit prices in VND for one showtime after the day type is resolved (BR-02, BR-03). */
public record DayPrices(DayType dayType, long adult, long student, long couple) {
}

package com.cinebot.membership.domain;

/** VIP lifecycle event produced by a confirmation or the daily evaluation (BR-18). */
public enum VipEvent {
    VIP_GRANTED,
    VIP_RENEWED,
    VIP_LAPSED
}

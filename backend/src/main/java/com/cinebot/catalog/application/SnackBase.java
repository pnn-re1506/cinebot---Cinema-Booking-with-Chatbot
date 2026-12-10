package com.cinebot.catalog.application;

/** Snack fields shared by every caller. The VIP price is applied after this leaves the cache. */
public record SnackBase(
        long id,
        String code,
        String name,
        String description,
        String imageUrl,
        boolean combo,
        long price) {
}

package com.cinebot.catalog.application;

public record SnackSeed(
        String code, boolean combo, long price, int sortOrder, LocalizedText names, LocalizedText descriptions) {
}

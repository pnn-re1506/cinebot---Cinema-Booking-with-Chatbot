package com.cinebot.user.domain;

import java.util.Locale;

/** Normalised member email. Stored and compared in lower case. */
public final class EmailAddress {

    public static final int MAX_LENGTH = 254;

    private EmailAddress() {
    }

    public static String normalize(String raw) {
        if (raw == null) {
            return "";
        }
        return raw.trim().toLowerCase(Locale.ROOT);
    }

    public static boolean looksValid(String normalized) {
        if (normalized == null || normalized.isBlank() || normalized.length() > MAX_LENGTH || normalized.contains(" ")) {
            return false;
        }
        int at = normalized.indexOf('@');
        return at > 0 && at == normalized.lastIndexOf('@') && at < normalized.length() - 1;
    }
}

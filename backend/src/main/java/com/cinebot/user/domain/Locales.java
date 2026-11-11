package com.cinebot.user.domain;

/** Profile locales accepted by the contract ({@code vi}, {@code en}). */
public final class Locales {

    public static final String VI = "vi";
    public static final String EN = "en";

    private Locales() {
    }

    public static boolean isSupported(String locale) {
        return VI.equals(locale) || EN.equals(locale);
    }

    public static String orDefault(String locale) {
        if (locale == null || locale.isBlank()) {
            return VI;
        }
        return locale;
    }
}

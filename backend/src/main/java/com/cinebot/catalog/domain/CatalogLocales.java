package com.cinebot.catalog.domain;

import java.util.Locale;

/** Catalogue locales. Anything other than English falls back to Vietnamese (ARCHITECTURE §9.3). */
public final class CatalogLocales {

    public static final String VI = "vi";
    public static final String EN = "en";

    private CatalogLocales() {
    }

    public static String tag(Locale locale) {
        if (locale != null && EN.equalsIgnoreCase(locale.getLanguage())) {
            return EN;
        }
        return VI;
    }
}

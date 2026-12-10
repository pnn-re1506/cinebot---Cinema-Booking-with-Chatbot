package com.cinebot.catalog.infra;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.io.Serializable;
import java.util.Objects;

@Embeddable
public class GenreLocaleId implements Serializable {

    @Column(name = "genre_id")
    private long genreId;

    @Column(name = "locale")
    private String locale;

    protected GenreLocaleId() {
    }

    public GenreLocaleId(long genreId, String locale) {
        this.genreId = genreId;
        this.locale = locale;
    }

    public long getGenreId() {
        return genreId;
    }

    public String getLocale() {
        return locale;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof GenreLocaleId that)) {
            return false;
        }
        return genreId == that.genreId && Objects.equals(locale, that.locale);
    }

    @Override
    public int hashCode() {
        return Objects.hash(genreId, locale);
    }
}

package com.cinebot.catalog.infra;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.io.Serializable;
import java.util.Objects;

@Embeddable
public class MovieLocaleId implements Serializable {

    @Column(name = "movie_id")
    private long movieId;

    @Column(name = "locale")
    private String locale;

    protected MovieLocaleId() {
    }

    public MovieLocaleId(long movieId, String locale) {
        this.movieId = movieId;
        this.locale = locale;
    }

    public long getMovieId() {
        return movieId;
    }

    public String getLocale() {
        return locale;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof MovieLocaleId that)) {
            return false;
        }
        return movieId == that.movieId && Objects.equals(locale, that.locale);
    }

    @Override
    public int hashCode() {
        return Objects.hash(movieId, locale);
    }
}

package com.cinebot.catalog.infra;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "movie_translations")
public class MovieTranslationEntity {

    @EmbeddedId
    private MovieLocaleId id;

    @Column(nullable = false)
    private String title;

    @Column(nullable = false)
    private String synopsis;

    protected MovieTranslationEntity() {
    }

    public MovieTranslationEntity(long movieId, String locale, String title, String synopsis) {
        this.id = new MovieLocaleId(movieId, locale);
        this.title = title;
        this.synopsis = synopsis;
    }

    public long getMovieId() {
        return id.getMovieId();
    }

    public String getLocale() {
        return id.getLocale();
    }

    public String getTitle() {
        return title;
    }

    public String getSynopsis() {
        return synopsis;
    }
}

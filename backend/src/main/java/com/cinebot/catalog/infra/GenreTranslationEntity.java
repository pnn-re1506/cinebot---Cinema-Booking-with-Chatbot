package com.cinebot.catalog.infra;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "genre_translations")
public class GenreTranslationEntity {

    @EmbeddedId
    private GenreLocaleId id;

    @Column(nullable = false)
    private String name;

    protected GenreTranslationEntity() {
    }

    public GenreTranslationEntity(long genreId, String locale, String name) {
        this.id = new GenreLocaleId(genreId, locale);
        this.name = name;
    }

    public long getGenreId() {
        return id.getGenreId();
    }

    public String getLocale() {
        return id.getLocale();
    }

    public String getName() {
        return name;
    }
}

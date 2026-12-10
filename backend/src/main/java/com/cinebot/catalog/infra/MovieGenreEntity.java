package com.cinebot.catalog.infra;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "movie_genres")
public class MovieGenreEntity {

    @EmbeddedId
    private MovieGenreId id;

    @Column(name = "sort_order", nullable = false)
    private int sortOrder;

    protected MovieGenreEntity() {
    }

    public MovieGenreEntity(long movieId, long genreId, int sortOrder) {
        this.id = new MovieGenreId(movieId, genreId);
        this.sortOrder = sortOrder;
    }

    public long getMovieId() {
        return id.getMovieId();
    }

    public long getGenreId() {
        return id.getGenreId();
    }

    public int getSortOrder() {
        return sortOrder;
    }
}

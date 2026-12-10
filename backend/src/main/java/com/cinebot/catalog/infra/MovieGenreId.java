package com.cinebot.catalog.infra;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.io.Serializable;
import java.util.Objects;

@Embeddable
public class MovieGenreId implements Serializable {

    @Column(name = "movie_id")
    private long movieId;

    @Column(name = "genre_id")
    private long genreId;

    protected MovieGenreId() {
    }

    public MovieGenreId(long movieId, long genreId) {
        this.movieId = movieId;
        this.genreId = genreId;
    }

    public long getMovieId() {
        return movieId;
    }

    public long getGenreId() {
        return genreId;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof MovieGenreId that)) {
            return false;
        }
        return movieId == that.movieId && genreId == that.genreId;
    }

    @Override
    public int hashCode() {
        return Objects.hash(movieId, genreId);
    }
}

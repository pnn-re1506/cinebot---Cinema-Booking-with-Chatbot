package com.cinebot.catalog.infra;

import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface MovieGenreRepository extends JpaRepository<MovieGenreEntity, MovieGenreId> {

    List<MovieGenreEntity> findByIdMovieIdIn(Collection<Long> movieIds);

    @Query("select mg.id.movieId from MovieGenreEntity mg where mg.id.genreId = :genreId")
    List<Long> findMovieIdsByGenreId(@Param("genreId") long genreId);
}

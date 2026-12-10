package com.cinebot.catalog.infra;

import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MovieTranslationRepository extends JpaRepository<MovieTranslationEntity, MovieLocaleId> {

    List<MovieTranslationEntity> findByIdMovieId(long movieId);

    List<MovieTranslationEntity> findByIdMovieIdIn(Collection<Long> movieIds);
}

package com.cinebot.catalog.infra;

import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MovieCreditRepository extends JpaRepository<MovieCreditEntity, Long> {

    List<MovieCreditEntity> findByMovieId(long movieId);

    List<MovieCreditEntity> findByMovieIdIn(Collection<Long> movieIds);
}

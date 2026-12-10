package com.cinebot.catalog.infra;

import com.cinebot.common.domain.MovieStatus;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MovieRepository extends JpaRepository<MovieEntity, Long> {

    Optional<MovieEntity> findBySlug(String slug);

    List<MovieEntity> findByStatus(MovieStatus status);
}

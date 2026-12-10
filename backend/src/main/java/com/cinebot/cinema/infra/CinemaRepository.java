package com.cinebot.cinema.infra;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CinemaRepository extends JpaRepository<CinemaEntity, Long> {

    Optional<CinemaEntity> findByName(String name);

    Optional<CinemaEntity> findFirstBySeedTrueOrderByIdAsc();

    Optional<CinemaEntity> findFirstByOrderByIdAsc();
}

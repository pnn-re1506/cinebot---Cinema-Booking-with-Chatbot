package com.cinebot.catalog.infra;

import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface GenreTranslationRepository extends JpaRepository<GenreTranslationEntity, GenreLocaleId> {

    List<GenreTranslationEntity> findByIdGenreIdIn(Collection<Long> genreIds);
}

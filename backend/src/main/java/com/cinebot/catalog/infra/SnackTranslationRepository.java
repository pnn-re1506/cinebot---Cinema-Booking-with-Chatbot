package com.cinebot.catalog.infra;

import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SnackTranslationRepository extends JpaRepository<SnackTranslationEntity, SnackLocaleId> {

    List<SnackTranslationEntity> findByIdSnackIdIn(Collection<Long> snackIds);
}

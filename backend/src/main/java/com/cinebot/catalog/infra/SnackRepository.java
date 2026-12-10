package com.cinebot.catalog.infra;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SnackRepository extends JpaRepository<SnackEntity, Long> {

    Optional<SnackEntity> findByCode(String code);

    List<SnackEntity> findByActiveTrueOrderBySortOrderAscIdAsc();
}

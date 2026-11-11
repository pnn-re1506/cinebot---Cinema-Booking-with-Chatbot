package com.cinebot.common.fallback;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Locale;
import org.junit.jupiter.api.Test;

class CatalogQueryServiceFallbackTest {

    private final CatalogQueryServiceFallback fallback = new CatalogQueryServiceFallback();

    @Test
    void readsAreEmpty() {
        assertThat(fallback.findMovie(1L)).isEmpty();
        assertThat(fallback.findMovieBySlug("any")).isEmpty();
        assertThat(fallback.findMovieDisplay(1L, Locale.ENGLISH)).isEmpty();
    }
}

package com.cinebot.catalog.api;

import com.cinebot.catalog.application.CatalogApi;
import com.cinebot.common.domain.MovieStatus;
import java.util.List;
import java.util.Locale;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class MovieController {

    private final CatalogApi catalog;

    public MovieController(CatalogApi catalog) {
        this.catalog = catalog;
    }

    @GetMapping("/api/movies")
    public List<MovieSummaryResponse> list(
            @RequestParam(required = false, defaultValue = "NOW_SHOWING") PublicMovieStatus status,
            @RequestParam(required = false) String genre,
            Locale locale) {
        return catalog.list(MovieStatus.valueOf(status.name()), genre, locale);
    }

    @GetMapping("/api/movies/{slug}")
    public MovieDetailResponse detail(@PathVariable String slug, Locale locale) {
        return catalog.detail(slug, locale);
    }
}

package com.cinebot.catalog.api;

import com.cinebot.catalog.application.CatalogApi;
import java.util.List;
import java.util.Locale;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class SnackController {

    private final CatalogApi catalog;

    public SnackController(CatalogApi catalog) {
        this.catalog = catalog;
    }

    @GetMapping("/api/snacks")
    public List<SnackResponse> list(Locale locale, Authentication authentication) {
        return catalog.snacks(CurrentUsers.id(authentication), locale);
    }
}

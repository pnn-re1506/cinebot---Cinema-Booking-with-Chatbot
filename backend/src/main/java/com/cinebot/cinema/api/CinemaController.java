package com.cinebot.cinema.api;

import com.cinebot.cinema.application.CinemaQueryService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class CinemaController {

    private final CinemaQueryService cinema;

    public CinemaController(CinemaQueryService cinema) {
        this.cinema = cinema;
    }

    @GetMapping("/api/cinema")
    public CinemaResponse get() {
        return cinema.get();
    }
}

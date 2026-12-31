package com.yogesh.bookmyshowbackend.controller;

import com.yogesh.bookmyshowbackend.dto.MovieResponse;
import com.yogesh.bookmyshowbackend.service.CatalogService;
import jakarta.validation.constraints.NotBlank;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/movies")
@Validated
public class MovieController {

    private final CatalogService catalogService;

    public MovieController(CatalogService catalogService) {
        this.catalogService = catalogService;
    }

    @GetMapping
    public List<MovieResponse> movies(@RequestParam @NotBlank String city) {
        return catalogService.movies(city.trim());
    }
}

package com.yogesh.bookmyshowbackend.controller;

import com.yogesh.bookmyshowbackend.dto.TheatreResponse;
import com.yogesh.bookmyshowbackend.service.CatalogService;
import jakarta.validation.constraints.NotBlank;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@Validated
public class TheatreController {

    private final CatalogService catalogService;

    public TheatreController(CatalogService catalogService) {
        this.catalogService = catalogService;
    }

    @GetMapping("/api/cities")
    public List<String> cities() {
        return catalogService.cities();
    }

    @GetMapping("/api/theatres")
    public List<TheatreResponse> theatres(@RequestParam @NotBlank String city) {
        return catalogService.theatres(city.trim());
    }
}

package com.yogesh.bookmyshowbackend.controller;

import com.yogesh.bookmyshowbackend.dto.SeatStatusResponse;
import com.yogesh.bookmyshowbackend.dto.ShowResponse;
import com.yogesh.bookmyshowbackend.service.CatalogService;
import jakarta.validation.constraints.NotBlank;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/shows")
@Validated
public class ShowController {

    private final CatalogService catalogService;

    public ShowController(CatalogService catalogService) {
        this.catalogService = catalogService;
    }

    @GetMapping
    public List<ShowResponse> shows(@RequestParam @NotBlank String city,
                                    @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                                    @RequestParam(required = false) Long movieId) {
        return catalogService.shows(city.trim(), date, movieId);
    }

    @GetMapping("/{showId}/seats")
    public List<SeatStatusResponse> seats(@PathVariable Long showId) {
        return catalogService.seatStatuses(showId);
    }
}

package com.yogesh.bookmyshowbackend.controller;

import com.yogesh.bookmyshowbackend.dto.BookingResponse;
import com.yogesh.bookmyshowbackend.dto.CancelBookingRequest;
import com.yogesh.bookmyshowbackend.dto.CreateBookingRequest;
import com.yogesh.bookmyshowbackend.service.BookingService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/bookings")
@Validated
public class BookingController {

    private final BookingService bookingService;

    public BookingController(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    @PostMapping("/shows/{showId}")
    @ResponseStatus(HttpStatus.CREATED)
    public BookingResponse book(@PathVariable Long showId, @Valid @RequestBody CreateBookingRequest request) {
        return bookingService.book(showId,request);
    }

    @PostMapping("/{bookingId}/cancel")
    public BookingResponse cancel(@PathVariable Long bookingId, @Valid @RequestBody CancelBookingRequest request) {
        return bookingService.cancel(bookingId, request.profileId());
    }

    @GetMapping
    public List<BookingResponse> history(@RequestParam @NotNull @Positive Long profileId) {
        return bookingService.history(profileId);
    }

    @GetMapping("/{bookingId}")
    public BookingResponse find(@PathVariable Long bookingId,
                                @RequestParam @NotNull @Positive Long profileId) {
        return bookingService.find(bookingId, profileId);
    }
}

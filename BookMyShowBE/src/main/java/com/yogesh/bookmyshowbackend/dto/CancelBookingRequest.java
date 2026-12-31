package com.yogesh.bookmyshowbackend.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record CancelBookingRequest(@NotNull @Positive Long profileId) {
}
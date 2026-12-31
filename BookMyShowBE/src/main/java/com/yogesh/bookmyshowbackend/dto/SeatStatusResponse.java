package com.yogesh.bookmyshowbackend.dto;

import com.yogesh.bookmyshowbackend.entity.ShowSeat;

public record SeatStatusResponse(String seatLabel, String status) {
    public static SeatStatusResponse from(ShowSeat seat) {
        return new SeatStatusResponse(seat.seatLabel(), seat.isReserved() ? "BOOKED" : "AVAILABLE");
    }
}
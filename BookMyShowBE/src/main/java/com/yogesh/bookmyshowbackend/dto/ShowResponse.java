package com.yogesh.bookmyshowbackend.dto;

import com.yogesh.bookmyshowbackend.entity.Show;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record ShowResponse(Long id, MovieResponse movie, TheatreResponse theatre, LocalDateTime startAt,
                           LocalDateTime endAt, BigDecimal ticketPrice,int totalSeats, int availableSeats,
                           List<String> availableSeatLabels) {
    public static ShowResponse from(Show show,List<String> availableSeatLabels){
        return new ShowResponse(show.getId(),MovieResponse.from(show.getMovie()),TheatreResponse.from(show.getTheatre()),show.getStartAt(),show.getEndAt(),show.getTicketPrice(),show.getTotalSeats(), availableSeatLabels.size(),availableSeatLabels);
    }
}

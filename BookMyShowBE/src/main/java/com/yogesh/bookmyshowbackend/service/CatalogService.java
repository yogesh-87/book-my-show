package com.yogesh.bookmyshowbackend.service;

import com.yogesh.bookmyshowbackend.dto.MovieResponse;
import com.yogesh.bookmyshowbackend.dto.SeatStatusResponse;
import com.yogesh.bookmyshowbackend.dto.ShowResponse;
import com.yogesh.bookmyshowbackend.dto.TheatreResponse;
import com.yogesh.bookmyshowbackend.repository.MovieRepository;
import com.yogesh.bookmyshowbackend.repository.ShowRepository;
import com.yogesh.bookmyshowbackend.repository.ShowSeatRepository;
import com.yogesh.bookmyshowbackend.repository.TheatreRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
public class CatalogService {

    private final MovieRepository movieRepository;
    private final TheatreRepository theatreRepository;
    private final ShowRepository showRepository;
    private final ShowSeatRepository showSeatRepository;

    public CatalogService(MovieRepository movieRepository, TheatreRepository theatreRepository,
                          ShowRepository showRepository, ShowSeatRepository showSeatRepository) {
        this.movieRepository = movieRepository;
        this.theatreRepository = theatreRepository;
        this.showRepository = showRepository;
        this.showSeatRepository = showSeatRepository;
    }

    @Transactional(readOnly = true)
    public List<String> cities() {
        return theatreRepository.findDistinctCities();
    }

    @Transactional(readOnly = true)
    public List<MovieResponse> movies(String city) {
        return movieRepository.findActiveMoviesByCity(city).stream().map(MovieResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<TheatreResponse> theatres(String city) {
        return theatreRepository.findByCityIgnoreCaseOrderByName(city).stream().map(TheatreResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<ShowResponse> shows(String city, LocalDate date, Long movieId) {
        return showRepository.findActiveShows(city, date.atStartOfDay(), date.plusDays(1).atStartOfDay(), movieId)
                .stream()
                .map(show -> ShowResponse.from(show, showSeatRepository.findAvailableLabels(show.getId())))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<SeatStatusResponse> seatStatuses(Long showId) {
        if (!showRepository.existsById(showId)) {
            throw new ResourceNotFoundException("Show not found");
        }
        return showSeatRepository.findAllForShow(showId).stream().map(SeatStatusResponse::from).toList();
    }
}

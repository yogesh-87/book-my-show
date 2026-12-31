package com.yogesh.bookmyshowbackend.config;

import com.yogesh.bookmyshowbackend.entity.Movie;
import com.yogesh.bookmyshowbackend.entity.Show;
import com.yogesh.bookmyshowbackend.entity.ShowSeat;
import com.yogesh.bookmyshowbackend.entity.Theatre;
import com.yogesh.bookmyshowbackend.repository.MovieRepository;
import com.yogesh.bookmyshowbackend.repository.ShowRepository;
import com.yogesh.bookmyshowbackend.repository.ShowSeatRepository;
import com.yogesh.bookmyshowbackend.repository.TheatreRepository;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Component
public class SampleDataInitializer implements ApplicationRunner {

    private final MovieRepository movieRepository;
    private final TheatreRepository theatreRepository;
    private final ShowRepository showRepository;
    private final ShowSeatRepository showSeatRepository;

    public SampleDataInitializer(MovieRepository movieRepository, TheatreRepository theatreRepository,
                                 ShowRepository showRepository, ShowSeatRepository showSeatRepository) {
        this.movieRepository = movieRepository;
        this.theatreRepository = theatreRepository;
        this.showRepository = showRepository;
        this.showSeatRepository = showSeatRepository;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (movieRepository.count() > 0) {
            return;
        }

        List<Movie> movies = movieRepository.saveAll(List.of(
                new Movie("The Last Monsoon", "Hindi", "Drama", 128, "UA13+",
                        "A family reunites in a coastal town during the monsoon.", null, null),
                new Movie("Orbit One", "English", "Science Fiction", 142, "UA13+",
                        "A deep-space crew races to bring a stranded station home.", null, null),
                new Movie("City of Strings", "Hindi", "Musical", 119, "U",
                        "An aspiring musician discovers an unexpected mentor.", null, null),
                new Movie("The Hidden Fort", "Marathi", "Adventure", 134, "UA13+",
                        "Friends uncover a centuries-old mystery in the Western Ghats.", null, null)
        ));

        List<Theatre> theatres = theatreRepository.saveAll(List.of(
                new Theatre("Horizon Cinemas - Andheri", "Mumbai", "Andheri West, Mumbai"),
                new Theatre("PVR Phoenix", "Pune", "Viman Nagar, Pune"),
                new Theatre("Cinepolis Saket", "Delhi", "Saket District Centre, Delhi"),
                new Theatre("INOX Orion", "Bengaluru", "Rajajinagar, Bengaluru")
        ));

        List<ShowSeat> seats = new ArrayList<>();
        LocalDate firstShowDate = LocalDate.now().plusDays(1);
        for (int day = 0; day < 2; day++) {
            LocalDate showDate = firstShowDate.plusDays(day);
            for (Theatre theatre : theatres) {
                for (int movieIndex = 0; movieIndex < movies.size(); movieIndex++) {
                    LocalDateTime startAt = showDate.atTime(10 + movieIndex * 3, 0);
                    Show show = showRepository.save(new Show(null, movies.get(movieIndex), theatre,
                            startAt, startAt.plusHours(2), new BigDecimal("240.00").add(BigDecimal.valueOf(movieIndex * 20)), 24));
                    for (char row = 'A'; row <= 'D'; row++) {
                        for (int seatNumber = 1; seatNumber <= 6; seatNumber++) {
                            seats.add(new ShowSeat(show, row + String.valueOf(seatNumber)));
                        }
                    }
                }
            }
        }
        showSeatRepository.saveAll(seats);
    }
}
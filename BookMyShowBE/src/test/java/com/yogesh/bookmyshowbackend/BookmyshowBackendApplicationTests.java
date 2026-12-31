package com.yogesh.bookmyshowbackend;

import com.yogesh.bookmyshowbackend.config.SampleDataInitializer;
import com.yogesh.bookmyshowbackend.repository.MovieRepository;
import com.yogesh.bookmyshowbackend.repository.ShowRepository;
import com.yogesh.bookmyshowbackend.repository.ShowSeatRepository;
import com.yogesh.bookmyshowbackend.repository.TheatreRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest
class BookmyshowBackendApplicationTests {

    @Autowired
    private MovieRepository movieRepository;

    @Autowired
    private TheatreRepository theatreRepository;

    @Autowired
    private ShowRepository showRepository;

    @Autowired
    private ShowSeatRepository showSeatRepository;

    @Autowired
    private SampleDataInitializer sampleDataInitializer;

    @Test
    void contextLoads() {
    }

    @Test
    void initializesSampleCatalogAndSkipsExistingData() throws Exception {
        assertEquals(4, movieRepository.count());
        assertEquals(4, theatreRepository.count());
        assertEquals(32, showRepository.count());
        assertEquals(768, showSeatRepository.count());

        sampleDataInitializer.run(new DefaultApplicationArguments(new String[0]));

        assertEquals(4, movieRepository.count());
        assertEquals(4, theatreRepository.count());
        assertEquals(32, showRepository.count());
        assertEquals(768, showSeatRepository.count());
    }
}

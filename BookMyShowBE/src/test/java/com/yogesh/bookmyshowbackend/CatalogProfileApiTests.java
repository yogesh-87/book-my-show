package com.yogesh.bookmyshowbackend;

import com.yogesh.bookmyshowbackend.entity.Movie;
import com.yogesh.bookmyshowbackend.repository.MovieRepository;
import com.yogesh.bookmyshowbackend.repository.ShowRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
class CatalogProfileApiTests {

    @Autowired
    private WebApplicationContext webApplicationContext;

    @Autowired
    private MovieRepository movieRepository;

    @Autowired
    private ShowRepository showRepository;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext).build();
    }

    @Test
    void returnsCitiesAndMoviesForSelectedCityAsDtos() throws Exception {
        mockMvc.perform(get("/api/cities"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(4)))
                .andExpect(jsonPath("$[0]").value("Bengaluru"));

        mockMvc.perform(get("/api/movies").param("city", "Delhi"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(4)))
                .andExpect(jsonPath("$[0].title").value("City of Strings"))
                .andExpect(jsonPath("$[0].active").doesNotExist());

        mockMvc.perform(get("/api/movies").param("city", "Atlantis"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));

        mockMvc.perform(get("/api/movies").param("city", "  "))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void filtersTheatresAndShowsAndReturnsEmptyLists() throws Exception {
        mockMvc.perform(get("/api/theatres").param("city", "mUmBaI"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].city").value("Mumbai"));

        String date = showRepository.findAll().get(0).getStartAt().toLocalDate().toString();
        Movie movie = movieRepository.findByTitle("The Hidden Fort").orElseThrow();
        mockMvc.perform(get("/api/shows").param("city", "Bengaluru").param("date", date)
                        .param("movieId", movie.getId().toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].movie.title").value("The Hidden Fort"))
                .andExpect(jsonPath("$[0].theatre.city").value("Bengaluru"))
                .andExpect(jsonPath("$[0].availableSeats").value(24))
                .andExpect(jsonPath("$[0].availableSeatLabels", hasSize(24)));

        mockMvc.perform(get("/api/theatres").param("city", "Atlantis"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
        mockMvc.perform(get("/api/shows").param("city", "Atlantis").param("date", date))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void validatesProfileCreationAndReportsDuplicateContactsAsConflict() throws Exception {
        String unique = Long.toUnsignedString(System.nanoTime());
        String email = "profile" + unique + "@example.com";
        String phone = "555" + String.format("%07d", Math.abs(System.nanoTime() % 10_000_000));
        String payload = "{\"name\":\"API User\",\"email\":\"" + email + "\",\"phone\":\"" + phone + "\"}";

        mockMvc.perform(post("/api/profiles").contentType("application/json").content(payload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.name").value("API User"))
                .andExpect(jsonPath("$.email").value(email))
                .andExpect(jsonPath("$.password").doesNotExist());

        mockMvc.perform(post("/api/profiles").contentType("application/json").content(payload))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.path").value("/api/profiles"));

        String otherEmailPayload = "{\"name\":\"Another User\",\"email\":\"other" + unique +
                "@example.com\",\"phone\":\"" + phone + "\"}";
        mockMvc.perform(post("/api/profiles").contentType("application/json").content(otherEmailPayload))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));

        mockMvc.perform(post("/api/profiles").contentType("application/json")
                        .content("{\"name\":\"\",\"email\":\"invalid\",\"phone\":\"123\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }
}
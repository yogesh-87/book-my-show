package com.yogesh.bookmyshowbackend;

import com.yogesh.bookmyshowbackend.dto.CreateBookingRequest;
import com.yogesh.bookmyshowbackend.entity.Booking;
import com.yogesh.bookmyshowbackend.entity.Customer;
import com.yogesh.bookmyshowbackend.entity.Show;
import com.yogesh.bookmyshowbackend.repository.BookingRepository;
import com.yogesh.bookmyshowbackend.repository.CustomerRepository;
import com.yogesh.bookmyshowbackend.repository.ShowRepository;
import com.yogesh.bookmyshowbackend.service.BookingService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
class BookingHistoryCancellationTests {

    @Autowired
    private WebApplicationContext webApplicationContext;

    @Autowired
    private ShowRepository showRepository;

    @Autowired
    private CustomerRepository customerRepository;

    @Autowired
    private BookingRepository bookingRepository;

    @Autowired
    private BookingService bookingService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext).build();
    }

    @Test
    void returnsProfileScopedHistoryInNewestFirstOrderAndProtectsBookingDetails() throws Exception {
        Show show = showFor("City of Strings", "Pune");
        Customer owner = createCustomer();
        Customer anotherCustomer = createCustomer();
        LocalDateTime now = LocalDateTime.now();

        Booking older = new Booking(show, owner, new BigDecimal("240.00"), List.of("H1"));
        older.setBookedAt(now.minusDays(1));
        older = bookingRepository.saveAndFlush(older);
        Booking newer = new Booking(show, owner, new BigDecimal("260.00"), List.of("H2"));
        newer.setBookedAt(now);
        newer = bookingRepository.saveAndFlush(newer);
        Long newerBookingId = newer.getId();
        Long olderBookingId = older.getId();

        mockMvc.perform(get("/api/bookings").param("profileId", owner.getId().toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].id").value(newerBookingId))
                .andExpect(jsonPath("$[0].profileId").value(owner.getId()))
                .andExpect(jsonPath("$[1].id").value(olderBookingId))
                .andExpect(jsonPath("$[0].active").doesNotExist());

        mockMvc.perform(get("/api/bookings/{bookingId}", newerBookingId)
                        .param("profileId", owner.getId().toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(newerBookingId));
        mockMvc.perform(get("/api/bookings/{bookingId}", newerBookingId)
                        .param("profileId", anotherCustomer.getId().toString()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
        mockMvc.perform(get("/api/bookings").param("profileId", "999999999"))
                .andExpect(status().isNotFound());
    }

    @Test
    void cancellationIsProfileScopedAndReleasesSeatsOnlyOnce() throws Exception {
        Show show = showFor("Orbit One", "Pune");
        Customer owner = createCustomer();
        Customer anotherCustomer = createCustomer();
        Long bookingId = bookingService.book(show.getId(), new CreateBookingRequest(owner.getId(), List.of("A1"))).id();
        String ownerPayload = "{\"profileId\":" + owner.getId() + "}";
        String otherPayload = "{\"profileId\":" + anotherCustomer.getId() + "}";

        mockMvc.perform(post("/api/bookings/{bookingId}/cancel", bookingId)
                        .contentType("application/json").content(otherPayload))
                .andExpect(status().isNotFound());
        assertSeatStatus(show.getId(), "A1", "BOOKED");

        mockMvc.perform(post("/api/bookings/{bookingId}/cancel", bookingId)
                        .contentType("application/json").content(ownerPayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(bookingId))
                .andExpect(jsonPath("$.status").value("CANCELLED"));
        assertSeatStatus(show.getId(), "A1", "AVAILABLE");

        mockMvc.perform(post("/api/bookings/{bookingId}/cancel", bookingId)
                        .contentType("application/json").content(ownerPayload))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
        assertSeatStatus(show.getId(), "A1", "AVAILABLE");

        mockMvc.perform(get("/api/bookings/{bookingId}", bookingId)
                        .param("profileId", owner.getId().toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));
    }

    private Show showFor(String movieTitle, String city) {
        LocalDate showDate = LocalDate.now().plusDays(1);
        List<Show> shows = showRepository.findActiveShows(city, showDate.atStartOfDay(),
                showDate.plusDays(1).atStartOfDay(), null);
        return shows.stream().filter(show -> show.getMovie().getTitle().equals(movieTitle)).findFirst().orElseThrow();
    }

    private Customer createCustomer() {
        String unique = Long.toUnsignedString(System.nanoTime());
        String phone = "8" + String.format("%09d", Math.abs(System.nanoTime() % 1_000_000_000L));
        return customerRepository.saveAndFlush(new Customer("History User", "history" + unique + "@example.com", phone));
    }

    private void assertSeatStatus(Long showId, String seatLabel, String expectedStatus) throws Exception {
        mockMvc.perform(get("/api/shows/{showId}/seats", showId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].seatLabel").value(seatLabel))
                .andExpect(jsonPath("$[0].status").value(expectedStatus));
    }
}
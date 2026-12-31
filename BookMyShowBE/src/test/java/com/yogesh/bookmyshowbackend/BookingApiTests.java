package com.yogesh.bookmyshowbackend;

import com.yogesh.bookmyshowbackend.dto.CreateBookingRequest;
import com.yogesh.bookmyshowbackend.entity.Customer;
import com.yogesh.bookmyshowbackend.entity.Show;
import com.yogesh.bookmyshowbackend.entity.ShowSeat;
import com.yogesh.bookmyshowbackend.repository.BookingRepository;
import com.yogesh.bookmyshowbackend.repository.CustomerRepository;
import com.yogesh.bookmyshowbackend.repository.ShowRepository;
import com.yogesh.bookmyshowbackend.repository.ShowSeatRepository;
import com.yogesh.bookmyshowbackend.service.BookingService;
import com.yogesh.bookmyshowbackend.service.SeatsUnAvailabelException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.context.WebApplicationContext;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
class BookingApiTests {

    @Autowired
    private WebApplicationContext webApplicationContext;

    @Autowired
    private ShowRepository showRepository;

    @Autowired
    private ShowSeatRepository showSeatRepository;

    @Autowired
    private CustomerRepository customerRepository;

    @Autowired
    private BookingRepository bookingRepository;

    @Autowired
    private BookingService bookingService;

    @Autowired
    private PlatformTransactionManager transactionManager;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext).build();
    }

    @Test
    void booksAvailableSeatsAtTheServerPriceAndReturnsSeatStatuses() throws Exception {
        Show show = showFor("The Last Monsoon", "Mumbai");
        Customer customer = createCustomer();
        BigDecimal expectedTotal = show.getTicketPrice().multiply(BigDecimal.valueOf(2));

        mockMvc.perform(post("/api/bookings/shows/{showId}", show.getId())
                        .contentType("application/json")
                        .content(bookingPayload(customer.getId(), "a1", "A2")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.profileId").value(customer.getId()))
                .andExpect(jsonPath("$.seatLabels[0]").value("A1"))
                .andExpect(jsonPath("$.totalAmount").value(expectedTotal.doubleValue()))
                .andExpect(jsonPath("$.status").value("CONFIRMED"));

        mockMvc.perform(get("/api/shows/{showId}/seats", show.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].seatLabel").value("A1"))
                .andExpect(jsonPath("$[0].status").value("BOOKED"))
                .andExpect(jsonPath("$[1].seatLabel").value("A2"))
                .andExpect(jsonPath("$[1].status").value("BOOKED"));

        mockMvc.perform(get("/api/shows").param("city", "Mumbai")
                        .param("date", show.getStartAt().toLocalDate().toString())
                        .param("movieId", show.getMovie().getId().toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].availableSeats").value(22));
    }

    @Test
    void rejectsMissingDuplicateAndReservedSeatsWithoutPartialReservation() throws Exception {
        Show show = showFor("Orbit One", "Mumbai");
        Customer firstCustomer = createCustomer();
        Customer secondCustomer = createCustomer();

        mockMvc.perform(post("/api/bookings/shows/{showId}", show.getId())
                        .contentType("application/json")
                        .content(bookingPayload(firstCustomer.getId(), "A1", "X99")))
                .andExpect(status().isConflict());
        assertSeatAvailable(show, "A1");

        mockMvc.perform(post("/api/bookings/shows/{showId}", show.getId())
                        .contentType("application/json")
                        .content(bookingPayload(firstCustomer.getId(), "B1", "b1")))
                .andExpect(status().isConflict());
        assertSeatAvailable(show, "B1");

        mockMvc.perform(post("/api/bookings/shows/{showId}", show.getId())
                        .contentType("application/json")
                        .content(bookingPayload(firstCustomer.getId(), "C1")))
                .andExpect(status().isCreated());
        mockMvc.perform(post("/api/bookings/shows/{showId}", show.getId())
                        .contentType("application/json")
                        .content(bookingPayload(secondCustomer.getId(), "C1", "C2")))
                .andExpect(status().isConflict());
        assertSeatAvailable(show, "C2");
    }

    @Test
    void reservationAndBookingWritesRollBackWithTheOwningTransaction() {
        Show show = showFor("City of Strings", "Mumbai");
        Customer customer = createCustomer();
        long bookingsBefore = bookingRepository.count();
        TransactionTemplate transactionTemplate = new TransactionTemplate(transactionManager);

        assertThrows(IllegalStateException.class, () -> transactionTemplate.execute(status -> {
            bookingService.book(show.getId(), new CreateBookingRequest(customer.getId(), List.of("D1")));
            throw new IllegalStateException("Force transaction rollback");
        }));

        assertSeatAvailable(show, "D1");
        assertEquals(bookingsBefore, bookingRepository.count());
    }

    @Test
    void onlyOneConcurrentCustomerCanBookTheSameSeat() throws Exception {
        Show show = showFor("The Hidden Fort", "Mumbai");
        Customer firstCustomer = createCustomer();
        Customer secondCustomer = createCustomer();
        long bookingsBefore = bookingRepository.count();
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            Future<Boolean> first = executor.submit(() -> attemptBooking(show, firstCustomer, ready, start));
            Future<Boolean> second = executor.submit(() -> attemptBooking(show, secondCustomer, ready, start));
            ready.await(10, TimeUnit.SECONDS);
            start.countDown();

            int successfulBookings = (first.get(20, TimeUnit.SECONDS) ? 1 : 0)
                    + (second.get(20, TimeUnit.SECONDS) ? 1 : 0);
            assertEquals(1, successfulBookings);
            assertEquals(bookingsBefore + 1, bookingRepository.count());
            assertSeatBooked(show, "D6");
        } finally {
            executor.shutdownNow();
        }
    }

    private boolean attemptBooking(Show show, Customer customer, CountDownLatch ready, CountDownLatch start)
            throws InterruptedException {
        ready.countDown();
        if (!start.await(10, TimeUnit.SECONDS)) {
            throw new IllegalStateException("Concurrent booking test did not start");
        }
        try {
            bookingService.book(show.getId(), new CreateBookingRequest(customer.getId(), List.of("D6")));
            return true;
        } catch (SeatsUnAvailabelException exception) {
            return false;
        }
    }

    private Show showFor(String movieTitle, String city) {
        LocalDate showDate = LocalDate.now().plusDays(1);
        List<Show> shows = showRepository.findActiveShows(city, showDate.atStartOfDay(),
                showDate.plusDays(1).atStartOfDay(), null);
        return shows.stream().filter(show -> show.getMovie().getTitle().equals(movieTitle)).findFirst().orElseThrow();
    }

    private Customer createCustomer() {
        String unique = Long.toUnsignedString(System.nanoTime());
        String phone = "9" + String.format("%09d", Math.abs(System.nanoTime() % 1_000_000_000L));
        return customerRepository.saveAndFlush(new Customer("Booking User", "booking" + unique + "@example.com", phone));
    }

    private String bookingPayload(Long profileId, String... seats) {
        return "{\"profileId\":" + profileId + ",\"seatLabels\":[\"" + String.join("\",\"", seats) + "\"]}";
    }

    private void assertSeatAvailable(Show show, String seatLabel) {
        ShowSeat seat = findSeat(show, seatLabel);
        assertFalse(seat.isReserved());
    }

    private void assertSeatBooked(Show show, String seatLabel) {
        ShowSeat seat = findSeat(show, seatLabel);
        assertTrue(seat.isReserved());
    }

    private ShowSeat findSeat(Show show, String seatLabel) {
        return showSeatRepository.findAllForShow(show.getId()).stream()
                .filter(seat -> seat.seatLabel().equals(seatLabel)).findFirst().orElseThrow();
    }
}
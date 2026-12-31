package com.yogesh.bookmyshowbackend.service;

import com.yogesh.bookmyshowbackend.dto.BookingResponse;
import com.yogesh.bookmyshowbackend.dto.CreateBookingRequest;
import com.yogesh.bookmyshowbackend.entity.Booking;
import com.yogesh.bookmyshowbackend.entity.BookingStatus;
import com.yogesh.bookmyshowbackend.entity.Show;
import com.yogesh.bookmyshowbackend.entity.ShowSeat;
import com.yogesh.bookmyshowbackend.repository.BookingRepository;
import com.yogesh.bookmyshowbackend.repository.CustomerRepository;
import com.yogesh.bookmyshowbackend.repository.ShowRepository;
import com.yogesh.bookmyshowbackend.repository.ShowSeatRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;

@Service
public class BookingService {

    private final ShowRepository showRepository;
    private final ShowSeatRepository showSeatRepository;
    private final CustomerRepository customerRepository;
    private final BookingRepository bookingRepository;

    public BookingService(ShowRepository showRepository, ShowSeatRepository showSeatRepository, CustomerRepository customerRepository, BookingRepository bookingRepository) {
        this.showRepository = showRepository;
        this.showSeatRepository = showSeatRepository;
        this.customerRepository = customerRepository;
        this.bookingRepository = bookingRepository;
    }

    @Transactional
    public BookingResponse book(Long showId, CreateBookingRequest request) {
        if (request == null || request.profileId() == null || request.seatLabels() == null
                || request.seatLabels().isEmpty() || request.seatLabels().size() > 9
                || request.seatLabels().stream().anyMatch(label -> label == null || label.isBlank())) {
            throw new IllegalArgumentException("A profile and between 1 and 9 seat labels are required");
        }

        Show show = showRepository.findById(showId)
                .filter(Show::isActive)
                .orElseThrow(() -> new ResourceNotFoundException("Show not found"));
        var customer = customerRepository.findById(request.profileId())
                .orElseThrow(() -> new ResourceNotFoundException("Profile not found"));
        List<String> labels = request.seatLabels().stream()
                .map(label -> label.trim().toUpperCase(Locale.ROOT))
                .sorted()
                .toList();

        if (labels.stream().distinct().count() != labels.size()) {
            throw new SeatsUnAvailabelException("Duplicate seat labels are not allowed");
        }

        List<ShowSeat> selectedSeats = showSeatRepository.findForUpdate(showId, labels);
        if (selectedSeats.size() != labels.size() || selectedSeats.stream().anyMatch(ShowSeat::isReserved)) {
            throw new SeatsUnAvailabelException("One or more requested seats are unavailable");
        }

        selectedSeats.forEach(ShowSeat::reserve);
        BigDecimal total = show.getTicketPrice().multiply(BigDecimal.valueOf(labels.size()));
        Booking booking = bookingRepository.save(new Booking(show, customer, total, labels));
        return BookingResponse.from(booking);
    }

    @Transactional(readOnly = true)
    public List<BookingResponse> history(Long profileId) {
        if (!customerRepository.existsById(profileId)) {
            throw new ResourceNotFoundException("Profile not found");
        }
        return bookingRepository.findByCustomerIdOrderByBookedAtDesc(profileId).stream()
                .map(BookingResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public BookingResponse find(Long bookingId, Long profileId) {
        return bookingRepository.findByIdAndCustomerId(bookingId, profileId)
                .map(BookingResponse::from)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found"));
    }

    @Transactional
    public BookingResponse cancel(Long bookingId, Long profileId) {
        Booking booking = bookingRepository.findForUpdateByIdAndCustomerId(bookingId, profileId)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found"));
        if (booking.getStatus() != BookingStatus.CONFIRMED) {
            throw new BookingConflictException("Only confirmed bookings can be cancelled");
        }

        List<String> labels = booking.getSeatLabels().stream().sorted().toList();
        List<ShowSeat> seats = showSeatRepository.findForUpdate(booking.getShow().getId(), labels);
        if (seats.size() != labels.size() || seats.stream().anyMatch(seat -> !seat.isReserved())) {
            throw new BookingConflictException("The booking seats are no longer reserved");
        }

        seats.forEach(ShowSeat::release);
        booking.setStatus(BookingStatus.CANCELLED);
        return BookingResponse.from(booking);
    }
}

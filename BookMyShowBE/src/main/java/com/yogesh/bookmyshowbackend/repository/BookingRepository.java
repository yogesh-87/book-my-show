package com.yogesh.bookmyshowbackend.repository;

import com.yogesh.bookmyshowbackend.entity.Booking;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface BookingRepository extends JpaRepository<Booking,Long> {

    List<Booking> findByCustomerPhoneOrderByBookedAtDesc(String customerPhone);

    Optional<Booking> findByIdAndCustomerPhone(Long id,String customerPhone);

    List<Booking> findByCustomerIdOrderByBookedAtDesc(Long customerId);

    Optional<Booking> findByIdAndCustomerId(Long id,Long customerId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select b from Booking b where b.id = :bookingId and b.customer.id = :customerId")
    Optional<Booking> findForUpdateByIdAndCustomerId(@Param("bookingId") Long bookingId,
                                                     @Param("customerId") Long customerId);
}

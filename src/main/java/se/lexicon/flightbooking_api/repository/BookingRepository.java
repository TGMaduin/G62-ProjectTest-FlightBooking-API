package se.lexicon.flightbooking_api.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import se.lexicon.flightbooking_api.entity.Booking;
import se.lexicon.flightbooking_api.enums.BookingStatus;

import java.util.List;
import java.util.Optional;

public interface BookingRepository extends JpaRepository<Booking, Long> {

    boolean existsByBookingReference(String bookingReference);

    Optional<Booking> findByBookingReferenceIgnoreCase(
            String bookingReference
    );

    Optional<Booking> findByBookingReferenceIgnoreCaseAndContactEmailIgnoreCase(
            String bookingReference,
            String contactEmail
    );

    List<Booking> findByContactEmailIgnoreCaseOrderByBookingTimeDesc(
            String contactEmail
    );

    List<Booking> findByContactEmailIgnoreCaseAndStatusOrderByBookingTimeDesc(
            String contactEmail,
            BookingStatus status
    );

    @Query("""
            SELECT b.flightCabin.id
            FROM Booking b
            WHERE UPPER(b.bookingReference) = UPPER(:reference)
            AND LOWER(b.contactEmail) = LOWER(:email)
            """)
    Optional<Long> findCabinIdByReferenceAndEmail(
            @Param("reference") String reference,
            @Param("email") String email
    );

    @Query("""
            SELECT COALESCE(SUM(b.passengerCount), 0)
            FROM Booking b
            WHERE b.flightCabin.id = :flightCabinId
            AND b.status = :status
            """)
    long sumPassengerCountByStatus(
            @Param("flightCabinId") Long flightCabinId,
            @Param("status") BookingStatus status
    );
}
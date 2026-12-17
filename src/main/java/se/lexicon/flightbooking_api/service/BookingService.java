package se.lexicon.flightbooking_api.service;

import jakarta.validation.Validator;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import se.lexicon.flightbooking_api.dto.booking.*;
import se.lexicon.flightbooking_api.entity.Booking;
import se.lexicon.flightbooking_api.entity.FlightCabin;
import se.lexicon.flightbooking_api.enums.BookingStatus;
import se.lexicon.flightbooking_api.repository.BookingRepository;
import se.lexicon.flightbooking_api.repository.FlightCabinRepository;

import java.security.SecureRandom;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class BookingService {

    private static final String REFERENCE_CHARACTERS =
            "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final int REFERENCE_LENGTH = 6;
    private static final SecureRandom RANDOM = new SecureRandom();

    private final BookingRepository bookingRepository;
    private final FlightCabinRepository flightCabinRepository;
    private final Validator validator;

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public BookingDTO createBooking(BookingRequestDTO request) {

        validate(request);
        FlightCabin cabin = lockCabin(request.flightCabinId());

        if (!cabin.getFlight().getDepartureTime().isAfter(Instant.now())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "The flight has already departed."
            );
        }

        if (cabin.getPricePerPassenger()
                .compareTo(request.expectedPricePerPassenger()) != 0) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "The price has changed. Please review the updated price."
            );
        }

        long confirmedPassengers = bookingRepository.sumPassengerCountByStatus(
                cabin.getId(), BookingStatus.CONFIRMED
        );

        long availableSeats = cabin.getCapacity()
                - cabin.getInitialBookedSeats()
                - confirmedPassengers;

        if (availableSeats < request.passengerCount()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Not enough seats available. Available seats: "
                            + Math.max(0, availableSeats)
            );
        }

        Booking booking = Booking.builder()
                .bookingReference(generateReference())
                .flightCabin(cabin)
                .contactName(request.contactName().strip())
                .contactEmail(normalizeEmail(request.contactEmail()))
                .passengerCount(request.passengerCount())
                .bookedPricePerPassenger(cabin.getPricePerPassenger())
                .bookingTime(Instant.now())
                .status(BookingStatus.CONFIRMED)
                .build();

        try {
            return BookingDTO.from(bookingRepository.saveAndFlush(booking));
        } catch (DataIntegrityViolationException e) {
            // The unique constraint also protects against a rare reference collision.
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "The booking could not be saved. Please try again.",
                    e
            );
        }
    }

    public List<BookingDTO> findByEmail(String email, BookingStatus status) {

        String normalizedEmail = normalizeEmail(email);
        List<Booking> bookings;

        if (status == null) {
            bookings = bookingRepository
                    .findByContactEmailIgnoreCaseOrderByBookingTimeDesc(normalizedEmail);
        } else {
            bookings = bookingRepository
                    .findByContactEmailIgnoreCaseAndStatusOrderByBookingTimeDesc(
                            normalizedEmail, status
                    );
        }

        return bookings.stream().map(BookingDTO::from).toList();
    }

    public BookingDTO findByReference(String reference, String email) {
        return BookingDTO.from(findBooking(
                normalizeReference(reference), normalizeEmail(email)
        ));
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public BookingDTO cancelBooking(String reference, String email) {

        String normalizedReference = normalizeReference(reference);
        String normalizedEmail = normalizeEmail(email);

        // Fetch only the cabin ID first, not a potentially stale Booking entity.
        Long cabinId = bookingRepository.findCabinIdByReferenceAndEmail(
                normalizedReference, normalizedEmail
        ).orElseThrow(this::bookingNotFound);

        // Use the same lock order as createBooking.
        lockCabin(cabinId);

        Booking booking = findBooking(normalizedReference, normalizedEmail);

        if (booking.getStatus() == BookingStatus.CANCELLED) {
            return BookingDTO.from(booking);
        }

        if (!booking.getFlightCabin().getFlight()
                .getDepartureTime().isAfter(Instant.now())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "The flight has already departed."
            );
        }

        booking.setStatus(BookingStatus.CANCELLED);
        return BookingDTO.from(bookingRepository.saveAndFlush(booking));
    }

    private FlightCabin lockCabin(Long cabinId) {
        return flightCabinRepository.findByIdForUpdate(cabinId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Flight cabin not found."
                ));
    }

    private Booking findBooking(String reference, String email) {
        return bookingRepository
                .findByBookingReferenceIgnoreCaseAndContactEmailIgnoreCase(
                        reference, email
                )
                .orElseThrow(this::bookingNotFound);
    }

    private ResponseStatusException bookingNotFound() {
        return new ResponseStatusException(
                HttpStatus.NOT_FOUND, "No matching booking found."
        );
    }

    private String normalizeEmail(String email) {
        String normalized = email == null
                ? null
                : email.strip().toLowerCase(Locale.ROOT);
        validate(new BookingContactDTO(normalized));
        return normalized;
    }

    private String normalizeReference(String reference) {
        if (reference == null || !reference.strip().matches("[A-Za-z0-9]{6}")) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Booking reference must contain six letters or digits."
            );
        }
        return reference.strip().toUpperCase(Locale.ROOT);
    }

    private String generateReference() {
        for (int attempt = 0; attempt < 10; attempt++) {
            StringBuilder reference = new StringBuilder(REFERENCE_LENGTH);

            for (int i = 0; i < REFERENCE_LENGTH; i++) {
                int index = RANDOM.nextInt(REFERENCE_CHARACTERS.length());
                reference.append(REFERENCE_CHARACTERS.charAt(index));
            }

            String candidate = reference.toString();
            if (!bookingRepository.existsByBookingReference(candidate)) {
                return candidate;
            }
        }

        throw new ResponseStatusException(
                HttpStatus.SERVICE_UNAVAILABLE,
                "Could not generate a booking reference."
        );
    }

    private void validate(Object request) {
        if (request == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "A request is required."
            );
        }

        var violations = validator.validate(request);
        if (!violations.isEmpty()) {
            String message = violations.stream()
                    .map(v -> v.getPropertyPath() + ": " + v.getMessage())
                    .sorted()
                    .collect(Collectors.joining(", "));

            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
        }
    }
}
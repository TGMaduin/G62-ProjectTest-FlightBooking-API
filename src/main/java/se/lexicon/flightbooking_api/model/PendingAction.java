package se.lexicon.flightbooking_api.model;

import se.lexicon.flightbooking_api.dto.booking.BookingDTO;
import se.lexicon.flightbooking_api.dto.booking.BookingRequestDTO;
import se.lexicon.flightbooking_api.dto.flight.CabinDTO;
import se.lexicon.flightbooking_api.dto.flight.FlightDetailsDTO;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

/**
 * An immutable snapshot of the action shown to the user.
 * Only ConfirmationService may execute it.
 */
public record PendingAction(
        UUID actionId,
        ActionType type,
        BookingRequestDTO bookingRequest,
        FlightDetailsDTO flightDetails,
        CabinDTO cabin,
        BookingDTO cancellation,
        Instant createdAt
) {
    private static final Duration LIFETIME = Duration.ofMinutes(5);

    public static PendingAction forBooking(
            BookingRequestDTO request,
            FlightDetailsDTO flight,
            CabinDTO cabin
    ) {
        return new PendingAction(
                UUID.randomUUID(),
                ActionType.BOOK_FLIGHT,
                request, flight, cabin, null, Instant.now()
        );
    }

    public static PendingAction forCancellation(BookingDTO booking) {
        return new PendingAction(
                UUID.randomUUID(),
                ActionType.CANCEL_BOOKING,
                null, null, null, booking, Instant.now()
        );
    }

    public Instant expiresAt() {
        return createdAt.plus(LIFETIME);
    }
}
package se.lexicon.flightbooking_api.dto;

import se.lexicon.flightbooking_api.dto.airport.AirportDTO;
import se.lexicon.flightbooking_api.dto.flight.AirlineDTO;
import se.lexicon.flightbooking_api.enums.CabinClass;
import se.lexicon.flightbooking_api.model.ActionType;
import se.lexicon.flightbooking_api.model.PendingAction;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.UUID;

/** Exact review information to display before confirmation. */
public record PendingActionDTO(
        UUID actionId,
        ActionType type,
        Long flightId,
        Long flightCabinId,
        String flightNumber,
        AirlineDTO airline,
        AirportDTO departureAirport,
        AirportDTO arrivalAirport,
        LocalDateTime departureLocalTime,
        LocalDateTime arrivalLocalTime,
        CabinClass cabinClass,
        int passengerCount,
        BigDecimal pricePerPassenger,
        BigDecimal totalPrice,
        String currency,
        String contactName,
        String contactEmail,
        String bookingReference,
        Instant expiresAt
) {
    public static PendingActionDTO from(PendingAction action) {

        if (action.type() == ActionType.BOOK_FLIGHT) {
            var flight = action.flightDetails();
            var cabin = action.cabin();
            var request = action.bookingRequest();

            return new PendingActionDTO(
                    action.actionId(), action.type(),
                    flight.flightId(), cabin.flightCabinId(),
                    flight.flightNumber(), flight.airline(),
                    flight.departureAirport(), flight.arrivalAirport(),
                    flight.departureLocalTime(), flight.arrivalLocalTime(),
                    cabin.cabinClass(), request.passengerCount(),
                    request.expectedPricePerPassenger(),
                    cabin.totalPrice(), cabin.currency(),
                    request.contactName(), request.contactEmail(),
                    null, action.expiresAt()
            );
        }

        var booking = action.cancellation();

        return new PendingActionDTO(
                action.actionId(), action.type(),
                booking.flightId(), booking.flightCabinId(),
                booking.flightNumber(), booking.airline(),
                booking.departureAirport(), booking.arrivalAirport(),
                booking.departureLocalTime(), booking.arrivalLocalTime(),
                booking.cabinClass(), booking.passengerCount(),
                booking.pricePerPassenger(), booking.totalPrice(), booking.currency(),
                booking.contactName(), booking.contactEmail(),
                booking.bookingReference(), action.expiresAt()
        );
    }
}
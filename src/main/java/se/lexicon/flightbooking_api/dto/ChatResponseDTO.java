package se.lexicon.flightbooking_api.dto;

import se.lexicon.flightbooking_api.dto.booking.BookingDTO;
import se.lexicon.flightbooking_api.dto.flight.FlightDetailsDTO;
import se.lexicon.flightbooking_api.dto.flight.FlightSearchResponseDTO;

import java.util.List;

public record ChatResponseDTO(
        String sessionId,
        String message,
        PendingActionDTO pendingAction,
        FlightSearchResponseDTO flightSearch,
        FlightDetailsDTO flightDetails,
        List<BookingDTO> bookings
) {
}
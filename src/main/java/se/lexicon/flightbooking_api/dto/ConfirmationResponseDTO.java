package se.lexicon.flightbooking_api.dto;

import se.lexicon.flightbooking_api.dto.booking.BookingDTO;

public record ConfirmationResponseDTO(
        String sessionId,
        boolean success,
        String message,
        BookingDTO booking
) {
}
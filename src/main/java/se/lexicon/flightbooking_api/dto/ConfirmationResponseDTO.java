package se.lexicon.flightbooking_api.dto;

public record ConfirmationResponseDTO(

        String sessionId,
        boolean success,
        String message

) {}
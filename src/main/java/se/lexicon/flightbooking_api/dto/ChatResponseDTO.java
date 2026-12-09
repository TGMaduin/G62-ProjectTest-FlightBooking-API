package se.lexicon.flightbooking_api.dto;

public record ChatResponseDTO(

        String sessionId,
        String message,
        PendingActionDTO pendingAction

) {}
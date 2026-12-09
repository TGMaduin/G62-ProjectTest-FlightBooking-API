package se.lexicon.flightbooking_api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record ConfirmationRequestDTO(

        @NotBlank(message = "Session ID is required")
        @Size(max = 100)
        String sessionId,

        @NotNull(message = "Action ID is required")
        UUID actionId,

        @NotNull(message = "Confirmation decision is required")
        Boolean confirmed

) {}
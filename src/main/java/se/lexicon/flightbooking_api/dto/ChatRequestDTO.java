package se.lexicon.flightbooking_api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ChatRequestDTO(

        @NotBlank(message = "Session ID is required")
        @Size(max = 100)
        String sessionId,

        @NotBlank(message = "Message is required")
        @Size(max = 4000)
        String message

) {}
package se.lexicon.flightbooking_api.dto.booking;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record BookingContactDTO(
        @NotBlank @Email @Size(max = 254) String email
) {
}
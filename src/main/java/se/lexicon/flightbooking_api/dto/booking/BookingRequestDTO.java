package se.lexicon.flightbooking_api.dto.booking;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;

public record BookingRequestDTO(
        @NotNull @Positive Long flightCabinId,
        @NotNull @Min(1) @Max(50) Integer passengerCount,
        @NotBlank @Size(max = 150) String contactName,
        @NotBlank @Email @Size(max = 254) String contactEmail,
        @NotNull @DecimalMin("0.01") @Digits(integer = 8, fraction = 2)
        BigDecimal expectedPricePerPassenger
) {
}
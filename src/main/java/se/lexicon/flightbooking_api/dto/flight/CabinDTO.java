package se.lexicon.flightbooking_api.dto.flight;

import se.lexicon.flightbooking_api.enums.CabinClass;

import java.math.BigDecimal;

public record CabinDTO(
        Long flightCabinId,
        CabinClass cabinClass,
        int capacity,
        int availableSeats,
        BigDecimal pricePerPassenger,
        BigDecimal totalPrice,
        String currency,
        boolean bookable
) {
}
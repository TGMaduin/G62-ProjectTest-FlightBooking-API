package se.lexicon.flightbooking_api.dto.flight;

import java.math.BigDecimal;
import java.time.LocalDate;

public record CalendarPriceDTO(
        LocalDate date,
        BigDecimal lowestPricePerPassenger,
        BigDecimal lowestTotalPrice,
        String currency,
        long availableFlights
) {
}
package se.lexicon.flightbooking_api.dto.flight;

import se.lexicon.flightbooking_api.dto.airport.AirportDTO;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;

public record FlightDetailsDTO(
        Long flightId,
        String flightNumber,
        AirlineDTO airline,
        AirportDTO departureAirport,
        AirportDTO arrivalAirport,
        Instant departureTime,
        Instant arrivalTime,
        LocalDateTime departureLocalTime,
        LocalDateTime arrivalLocalTime,
        int durationMinutes,
        String aircraftType,
        int passengerCount,
        List<CabinDTO> cabins
) {
}
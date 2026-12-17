package se.lexicon.flightbooking_api.dto.flight;

import se.lexicon.flightbooking_api.dto.airport.AirportDTO;
import se.lexicon.flightbooking_api.entity.Flight;
import se.lexicon.flightbooking_api.entity.FlightCabin;
import se.lexicon.flightbooking_api.enums.CabinClass;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;

public record FlightSearchResultDTO(
        Long flightId,
        Long flightCabinId,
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
        CabinClass cabinClass,
        int capacity,
        int availableSeats,
        int passengerCount,
        BigDecimal pricePerPassenger,
        BigDecimal totalPrice,
        String currency,
        boolean bookable
) {

    public static FlightSearchResultDTO from(
            FlightCabin cabin,
            int availableSeats,
            int passengerCount
    ) {

        Flight flight = cabin.getFlight();

        return new FlightSearchResultDTO(
                flight.getId(),
                cabin.getId(),
                flight.getFlightNumber(),
                AirlineDTO.from(flight.getAirline()),
                AirportDTO.from(flight.getDepartureAirport()),
                AirportDTO.from(flight.getArrivalAirport()),
                flight.getDepartureTime(),
                flight.getArrivalTime(),
                flight.getDepartureLocalTime(),
                flight.getArrivalLocalTime(),
                flight.getDurationMinutes(),
                flight.getAircraftType(),
                cabin.getCabinClass(),
                cabin.getCapacity(),
                availableSeats,
                passengerCount,
                cabin.getPricePerPassenger(),
                cabin.getPricePerPassenger().multiply(
                        BigDecimal.valueOf(passengerCount)
                ),
                "EUR",
                availableSeats >= passengerCount
        );
    }
}
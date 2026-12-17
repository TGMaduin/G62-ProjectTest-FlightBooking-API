package se.lexicon.flightbooking_api.dto.flight;

import se.lexicon.flightbooking_api.entity.Airline;

public record AirlineDTO(
        Long id,
        String iataCode,
        String name,
        String country
) {

    public static AirlineDTO from(Airline airline) {

        return new AirlineDTO(
                airline.getId(),
                airline.getIataCode(),
                airline.getName(),
                airline.getCountry()
        );
    }
}
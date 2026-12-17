package se.lexicon.flightbooking_api.dto.airport;

import se.lexicon.flightbooking_api.entity.Airport;

public record AirportDTO(
        Long id,
        String iataCode,
        String name,
        String city,
        String country,
        String timeZone
) {

    public static AirportDTO from(Airport airport) {

        return new AirportDTO(
                airport.getId(),
                airport.getIataCode(),
                airport.getName(),
                airport.getCity(),
                airport.getCountry(),
                airport.getTimeZone()
        );
    }
}
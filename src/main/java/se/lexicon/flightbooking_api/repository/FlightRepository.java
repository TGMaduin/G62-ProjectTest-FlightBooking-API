package se.lexicon.flightbooking_api.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import se.lexicon.flightbooking_api.entity.Flight;

import java.time.Instant;

public interface FlightRepository
        extends JpaRepository<Flight, Long> {

    boolean existsByAirlineIdAndFlightNumberAndDepartureTime(
            Long airlineId,
            String flightNumber,
            Instant departureTime
    );
}
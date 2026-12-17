package se.lexicon.flightbooking_api.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import se.lexicon.flightbooking_api.entity.Flight;

import java.time.Instant;
import java.util.List;

public interface FlightRepository
        extends JpaRepository<Flight, Long> {

    boolean existsByAirlineIdAndFlightNumberAndDepartureTime(
            Long airlineId,
            String flightNumber,
            Instant departureTime
    );

    @Query("""
            SELECT DISTINCT f.aircraftType
            FROM Flight f
            ORDER BY f.aircraftType
            """)
    List<String> findDistinctAircraftTypes();
}
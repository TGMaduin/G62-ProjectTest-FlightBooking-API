package se.lexicon.flightbooking_api.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import se.lexicon.flightbooking_api.entity.Airline;

import java.util.Optional;

public interface AirlineRepository
        extends JpaRepository<Airline, Long> {

    Optional<Airline> findByIataCodeIgnoreCase(String iataCode);
}
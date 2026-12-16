package se.lexicon.flightbooking_api.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import se.lexicon.flightbooking_api.entity.FlightCabin;
import se.lexicon.flightbooking_api.enums.CabinClass;

import java.util.List;
import java.util.Optional;

public interface FlightCabinRepository
        extends JpaRepository<FlightCabin, Long>,
        JpaSpecificationExecutor<FlightCabin> {

    List<FlightCabin> findByFlightId(Long flightId);

    Optional<FlightCabin> findByFlightIdAndCabinClass(
            Long flightId,
            CabinClass cabinClass
    );
}
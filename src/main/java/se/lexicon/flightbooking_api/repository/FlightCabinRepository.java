package se.lexicon.flightbooking_api.repository;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import se.lexicon.flightbooking_api.entity.FlightCabin;
import se.lexicon.flightbooking_api.enums.CabinClass;

import java.util.List;
import java.util.Optional;

public interface FlightCabinRepository
        extends JpaRepository<FlightCabin, Long>,
        JpaSpecificationExecutor<FlightCabin> {

    List<FlightCabin> findByFlightId(Long flightId);

    Optional<FlightCabin> findByFlightIdAndCabinClass(
            Long flightId, CabinClass cabinClass
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT c
            FROM FlightCabin c
            WHERE c.id = :id
            """)
    Optional<FlightCabin> findByIdForUpdate(@Param("id") Long id);
}
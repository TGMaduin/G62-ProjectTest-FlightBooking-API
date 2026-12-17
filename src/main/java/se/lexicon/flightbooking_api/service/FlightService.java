package se.lexicon.flightbooking_api.service;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import se.lexicon.flightbooking_api.dto.airport.AirportDTO;
import se.lexicon.flightbooking_api.dto.flight.*;
import se.lexicon.flightbooking_api.enums.BookingStatus;
import se.lexicon.flightbooking_api.repository.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class FlightService {

    private final FlightRepository flightRepository;
    private final FlightCabinRepository flightCabinRepository;
    private final BookingRepository bookingRepository;

    public FlightDetailsDTO findById(
            Long flightId,
            int passengerCount
    ) {

        if (passengerCount < 1 || passengerCount > 50) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Passenger count must be between 1 and 50."
            );
        }

        var flight = flightRepository.findById(flightId)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Flight not found."
                        )
                );

        boolean futureFlight =
                flight.getDepartureTime().isAfter(Instant.now());

        List<CabinDTO> cabins = flightCabinRepository
                .findByFlightId(flightId)
                .stream()
                .sorted(Comparator.comparing(
                        cabin -> cabin.getCabinClass().ordinal()
                ))
                .map(cabin -> {

                    long confirmedPassengers =
                            bookingRepository
                                    .sumPassengerCountByStatus(
                                            cabin.getId(),
                                            BookingStatus.CONFIRMED
                                    );

                    int availableSeats = Math.toIntExact(
                            cabin.getCapacity()
                                    - cabin.getInitialBookedSeats()
                                    - confirmedPassengers
                    );

                    return new CabinDTO(
                            cabin.getId(),
                            cabin.getCabinClass(),
                            cabin.getCapacity(),
                            availableSeats,
                            cabin.getPricePerPassenger(),
                            cabin.getPricePerPassenger().multiply(
                                    BigDecimal.valueOf(passengerCount)
                            ),
                            "EUR",
                            futureFlight
                                    && availableSeats >= passengerCount
                    );
                })
                .toList();

        return new FlightDetailsDTO(
                flight.getId(),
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
                passengerCount,
                cabins
        );
    }
}
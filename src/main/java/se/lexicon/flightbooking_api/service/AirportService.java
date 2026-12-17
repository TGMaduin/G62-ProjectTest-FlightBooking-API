package se.lexicon.flightbooking_api.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import se.lexicon.flightbooking_api.dto.airport.AirportDTO;
import se.lexicon.flightbooking_api.dto.flight.AirlineDTO;
import se.lexicon.flightbooking_api.repository.AirportRepository;
import se.lexicon.flightbooking_api.repository.AirlineRepository;

import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AirportService {

    private final AirportRepository airportRepository;
    private final AirlineRepository airlineRepository;

    public List<AirportDTO> findAirports(String query) {

        String search = query == null
                ? ""
                : query.trim().toLowerCase(Locale.ROOT);

        return airportRepository
                .findAll(Sort.by("city", "iataCode"))
                .stream()
                .map(AirportDTO::from)
                .filter(airport ->
                        contains(airport.iataCode(), search)
                                || contains(airport.name(), search)
                                || contains(airport.city(), search)
                                || contains(airport.country(), search)
                )
                .toList();
    }

    public List<AirlineDTO> findAirlines() {

        return airlineRepository
                .findAll(Sort.by("name"))
                .stream()
                .map(AirlineDTO::from)
                .toList();
    }

    private boolean contains(
            String value,
            String search
    ) {

        return value.toLowerCase(Locale.ROOT)
                .contains(search);
    }
}
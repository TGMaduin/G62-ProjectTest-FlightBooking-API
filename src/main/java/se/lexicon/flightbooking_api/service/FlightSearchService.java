package se.lexicon.flightbooking_api.service;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import se.lexicon.flightbooking_api.dto.flight.*;
import se.lexicon.flightbooking_api.repository.AirportRepository;
import se.lexicon.flightbooking_api.repository.FlightSearchRepository;

import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class FlightSearchService {

    private final FlightSearchRepository flightSearchRepository;
    private final AirportRepository airportRepository;
    private final Validator validator;

    public FlightSearchResponseDTO search(
            FlightSearchRequestDTO request
    ) {

        validateAndApplyDefaults(request);

        return flightSearchRepository.search(request);
    }

    public List<CalendarPriceDTO> calendar(
            FlightSearchRequestDTO request
    ) {

        validateAndApplyDefaults(request);

        return flightSearchRepository.calendar(request);
    }

    private void validateAndApplyDefaults(
            FlightSearchRequestDTO request
    ) {

        Set<ConstraintViolation<FlightSearchRequestDTO>>
                violations = validator.validate(request);

        if (!violations.isEmpty()) {

            var violation = violations.iterator().next();

            throw badRequest(
                    violation.getPropertyPath()
                            + ": "
                            + violation.getMessage()
            );
        }

        boolean missingDestination =
                request.getDestination() == null
                        || request.getDestination().isBlank();

        if (missingDestination
                && !request.isExploreDestinations()) {

            throw badRequest(
                    "A destination is required."
            );
        }

        if (missingDestination) {

            var airport = airportRepository
                    .findByIataCodeIgnoreCase(
                            request.getDeparture().trim()
                    )
                    .orElseThrow(() -> badRequest(
                            "Destination exploration requires "
                                    + "a specific departure airport IATA code."
                    ));

            request.setDeparture(airport.getIataCode());
        }

        LocalDate today = LocalDate.now(ZoneOffset.UTC);

        if (request.getDepartureDateFrom() == null) {

            request.setDepartureDateFrom(today);
        }

        if (request.getDepartureDateTo() == null) {

            request.setDepartureDateTo(
                    request.getDepartureDateFrom()
            );
        }

        if (request.getDepartureDateTo()
                .isBefore(request.getDepartureDateFrom())) {

            throw badRequest(
                    "End date cannot be before start date."
            );
        }

        long days = ChronoUnit.DAYS.between(
                request.getDepartureDateFrom(),
                request.getDepartureDateTo()
        );

        if (days > 89) {

            throw badRequest(
                    "The search period cannot exceed 90 days."
            );
        }

        if ((long) request.getPage()
                * request.getSize() > Integer.MAX_VALUE) {

            throw badRequest(
                    "Requested page is too large."
            );
        }
    }

    private ResponseStatusException badRequest(
            String message
    ) {

        return new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                message
        );
    }
}
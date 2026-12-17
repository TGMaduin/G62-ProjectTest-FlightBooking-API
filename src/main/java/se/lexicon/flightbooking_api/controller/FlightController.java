package se.lexicon.flightbooking_api.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.web.bind.annotation.*;
import se.lexicon.flightbooking_api.dto.flight.*;
import se.lexicon.flightbooking_api.repository.FlightRepository;
import se.lexicon.flightbooking_api.service.FlightSearchService;
import se.lexicon.flightbooking_api.service.FlightService;

import java.util.List;

@RestController
@RequestMapping("/api/flights")
@RequiredArgsConstructor
public class FlightController {

    private final FlightSearchService flightSearchService;
    private final FlightService flightService;
    private final FlightRepository flightRepository;

    @GetMapping("/search")
    public FlightSearchResponseDTO search(
            @Valid
            @ParameterObject
            @ModelAttribute
            FlightSearchRequestDTO request
    ) {

        return flightSearchService.search(request);
    }

    @GetMapping("/calendar")
    public List<CalendarPriceDTO> calendar(
            @Valid
            @ParameterObject
            @ModelAttribute
            FlightSearchRequestDTO request
    ) {

        return flightSearchService.calendar(request);
    }

    @GetMapping("/aircraft-types")
    public List<String> aircraftTypes() {

        return flightRepository.findDistinctAircraftTypes();
    }

    @GetMapping("/{id}")
    public FlightDetailsDTO findById(
            @PathVariable Long id,
            @RequestParam(defaultValue = "1")
            int passengerCount
    ) {

        return flightService.findById(
                id,
                passengerCount
        );
    }
}
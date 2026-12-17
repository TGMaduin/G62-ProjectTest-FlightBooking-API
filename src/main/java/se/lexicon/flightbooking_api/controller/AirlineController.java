package se.lexicon.flightbooking_api.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import se.lexicon.flightbooking_api.dto.flight.AirlineDTO;
import se.lexicon.flightbooking_api.service.AirportService;

import java.util.List;

@RestController
@RequestMapping("/api/airlines")
@RequiredArgsConstructor
public class AirlineController {

    private final AirportService airportService;

    @GetMapping
    public List<AirlineDTO> findAirlines() {

        return airportService.findAirlines();
    }
}
package se.lexicon.flightbooking_api.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import se.lexicon.flightbooking_api.dto.airport.AirportDTO;
import se.lexicon.flightbooking_api.service.AirportService;

import java.util.List;

@RestController
@RequestMapping("/api/airports")
@RequiredArgsConstructor
public class AirportController {

    private final AirportService airportService;

    @GetMapping
    public List<AirportDTO> findAirports(
            @RequestParam(required = false) String query
    ) {

        return airportService.findAirports(query);
    }
}
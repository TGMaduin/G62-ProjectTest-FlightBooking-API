package se.lexicon.flightbooking_api.tools;

import lombok.RequiredArgsConstructor;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import se.lexicon.flightbooking_api.dto.airport.AirportDTO;
import se.lexicon.flightbooking_api.dto.booking.BookingDTO;
import se.lexicon.flightbooking_api.dto.flight.*;
import se.lexicon.flightbooking_api.enums.*;
import se.lexicon.flightbooking_api.model.ChatTurnData;
import se.lexicon.flightbooking_api.model.ToolResult;
import se.lexicon.flightbooking_api.service.AirportService;
import se.lexicon.flightbooking_api.service.BookingService;
import se.lexicon.flightbooking_api.service.FlightSearchService;
import se.lexicon.flightbooking_api.service.FlightService;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeParseException;
import java.util.List;

@Component
@RequiredArgsConstructor
public class FlightTools {

    private final FlightSearchService flightSearchService;
    private final FlightService flightService;
    private final AirportService airportService;
    private final BookingService bookingService;

    @Tool(description = """
            Search available direct one-way flights in the reservation database.
            Departure and destination are airport IATA codes, cities or countries
            in English. Destination can only be omitted for explicitly requested
            exploration from one specific departure airport IATA code.
            Defaults: next seven calendar days including today when both dates are
            omitted, economy, one passenger, cheapest first, page 0, size 10.
            All prices are EUR. Only call with criteria supplied or agreed by the user.
            """)
    public ToolResult<FlightSearchResponseDTO> searchFlights(
            @ToolParam(description = "Departure airport IATA code, city or country")
            String departure,
            @ToolParam(description = "Arrival airport IATA code, city or country", required = false)
            String destination,
            @ToolParam(description = "True only for explicit open-destination exploration", required = false)
            Boolean exploreDestinations,
            @ToolParam(description = "First departure date, YYYY-MM-DD", required = false)
            String departureDateFrom,
            @ToolParam(description = "Last departure date, YYYY-MM-DD; omit for one specific date", required = false)
            String departureDateTo,
            @ToolParam(description = "Earliest local departure time HH:mm", required = false)
            String departureTimeFrom,
            @ToolParam(description = "Latest local departure time HH:mm", required = false)
            String departureTimeTo,
            @ToolParam(description = "Earliest local arrival time HH:mm", required = false)
            String arrivalTimeFrom,
            @ToolParam(description = "Latest local arrival time HH:mm", required = false)
            String arrivalTimeTo,
            @ToolParam(description = "Passengers, 1 to 50. Default 1", required = false)
            Integer passengerCount,
            @ToolParam(description = "Cabin class. Default ECONOMY", required = false)
            CabinClass cabinClass,
            @ToolParam(description = "Maximum price per passenger in EUR", required = false)
            BigDecimal maxPricePerPassenger,
            @ToolParam(description = "Maximum total group price in EUR", required = false)
            BigDecimal maxTotalPrice,
            @ToolParam(description = "Include only these airline IATA codes or names", required = false)
            List<String> airlines,
            @ToolParam(description = "Exclude these airline IATA codes or names", required = false)
            List<String> excludedAirlines,
            @ToolParam(description = "Aircraft type, e.g. Airbus A320neo", required = false)
            String aircraftType,
            @ToolParam(description = "Maximum flight duration in minutes", required = false)
            Integer maxDurationMinutes,
            @ToolParam(description = "Sort order, default PRICE_ASC", required = false)
            FlightSortOption sortBy,
            @ToolParam(description = "Zero-based page number", required = false)
            Integer page,
            @ToolParam(description = "Results per page, 1 to 20, default 10", required = false)
            Integer size,
            ToolContext toolContext
    ) {
        ChatTurnData turn = ChatTurnData.from(toolContext);
        turn.setFlightSearch(null);

        try {
            var request = new FlightSearchRequestDTO();
            request.setDeparture(trim(departure));
            request.setDestination(trim(destination));
            request.setExploreDestinations(Boolean.TRUE.equals(exploreDestinations));

            LocalDate from = parseDate(departureDateFrom);
            LocalDate to = parseDate(departureDateTo);

            if (from == null && to == null) {
                from = LocalDate.now(ZoneOffset.UTC);
                to = from.plusDays(6);
            } else if (from == null) {
                from = LocalDate.now(ZoneOffset.UTC);
            } else if (to == null) {
                to = from;
            }

            request.setDepartureDateFrom(from);
            request.setDepartureDateTo(to);
            request.setDepartureTimeFrom(parseTime(departureTimeFrom));
            request.setDepartureTimeTo(parseTime(departureTimeTo));
            request.setArrivalTimeFrom(parseTime(arrivalTimeFrom));
            request.setArrivalTimeTo(parseTime(arrivalTimeTo));
            request.setPassengerCount(passengerCount == null ? 1 : passengerCount);
            request.setCabinClass(cabinClass == null ? CabinClass.ECONOMY : cabinClass);
            request.setMaxPricePerPassenger(maxPricePerPassenger);
            request.setMaxTotalPrice(maxTotalPrice);
            request.setAirlines(cleanList(airlines));
            request.setExcludedAirlines(cleanList(excludedAirlines));
            request.setAircraftType(trim(aircraftType));
            request.setMaxDurationMinutes(maxDurationMinutes);
            request.setIncludeSoldOut(false);
            request.setSortBy(sortBy == null ? FlightSortOption.PRICE_ASC : sortBy);
            request.setPage(page == null ? 0 : page);
            request.setSize(size == null ? 10 : Math.min(size, 20));

            FlightSearchResponseDTO response = flightSearchService.search(request);
            turn.setFlightSearch(response);

            String message = response.totalElements() == 0
                    ? "No available flights match the criteria."
                    : "Matching flights retrieved. Page " + (response.page() + 1)
                    + " of " + response.totalPages() + ".";
            return ToolResult.ok(message, response);

        } catch (DateTimeParseException e) {
            return ToolResult.error("Use YYYY-MM-DD dates and HH:mm times.");
        } catch (ResponseStatusException e) {
            return ToolResult.error(e.getReason());
        }
    }

    @Tool(description = """
            Find airport IATA codes from an airport name, city or country.
            Use English city and country names where necessary.
            Returns up to 20 matching airports.
            """)
    public ToolResult<List<AirportDTO>> searchAirports(
            @ToolParam(description = "Airport name, IATA code, city or country")
            String query
    ) {
        if (query == null || query.isBlank()) {
            return ToolResult.error("An airport, city or country is required.");
        }

        List<AirportDTO> airports = airportService.findAirports(query.trim());
        return ToolResult.ok(
                airports.isEmpty() ? "No matching airports." :
                        "Found " + airports.size() + " airports; showing up to 20.",
                airports.stream().limit(20).toList()
        );
    }

    @Tool(description = """
            Get the current details and all cabin classes for one specific
            flight database ID. Use a real ID from a search result or the user.
            """)
    public ToolResult<FlightDetailsDTO> getFlightDetails(
            @ToolParam(description = "Unique flight database ID, not flight number")
            Long flightId,
            @ToolParam(description = "Passenger count, default 1", required = false)
            Integer passengerCount,
            ToolContext toolContext
    ) {
        ChatTurnData turn = ChatTurnData.from(toolContext);
        turn.setFlightDetails(null);

        if (flightId == null || flightId <= 0) {
            return ToolResult.error("A valid flight ID is required.");
        }

        try {
            var details = flightService.findById(
                    flightId, passengerCount == null ? 1 : passengerCount
            );
            turn.setFlightDetails(details);
            return ToolResult.ok("Flight details retrieved.", details);

        } catch (ResponseStatusException e) {
            return ToolResult.error(e.getReason());
        }
    }

    @Tool(description = """
            Find a user's existing bookings by their supplied contact email.
            Includes both confirmed and cancelled bookings unless status is specified.
            Returns the 20 most recent matches at most. Read-only.
            """)
    public ToolResult<List<BookingDTO>> getMyBookings(
            @ToolParam(description = "Contact email supplied by the user")
            String email,
            @ToolParam(description = "Optional status filter: CONFIRMED or CANCELLED", required = false)
            BookingStatus status,
            ToolContext toolContext
    ) {
        ChatTurnData turn = ChatTurnData.from(toolContext);
        turn.setBookings(null);

        try {
            List<BookingDTO> bookings = bookingService.findByEmail(email, status);
            List<BookingDTO> displayed = bookings.stream().limit(20).toList();
            turn.setBookings(displayed);

            return ToolResult.ok(
                    bookings.size() + " matching bookings; showing up to 20.",
                    displayed
            );
        } catch (ResponseStatusException e) {
            return ToolResult.error(e.getReason());
        }
    }

    private List<String> cleanList(List<String> values) {
        return values == null ? List.of() : values.stream()
                .filter(value -> value != null && !value.isBlank())
                .map(String::trim).toList();
    }

    private String trim(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private LocalDate parseDate(String value) {
        return trim(value) == null ? null : LocalDate.parse(value.trim());
    }

    private LocalTime parseTime(String value) {
        return trim(value) == null ? null : LocalTime.parse(value.trim());
    }
}
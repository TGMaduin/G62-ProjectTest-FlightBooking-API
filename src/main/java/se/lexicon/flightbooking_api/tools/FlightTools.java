package se.lexicon.flightbooking_api.tools;

import lombok.RequiredArgsConstructor;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;
import se.lexicon.flightbooking_api.dto.AvailableFlightDTO;
import se.lexicon.flightbooking_api.dto.FlightBookingDTO;
import se.lexicon.flightbooking_api.service.FlightBookingService;

import java.time.LocalDate;
import java.util.List;
import java.util.Locale;

@Component
@RequiredArgsConstructor
public class FlightTools {

    private final FlightBookingService flightBookingService;

    @Tool(description = """
            Search for available flights in the reservation system.
            Optionally filter by destination, maximum price
            and departure date.
            Returns only flights matching the provided criteria.
            All parameters are optional.
            """)
    public List<AvailableFlightDTO> searchFlights(

            @ToolParam(
                    description = "Destination city, for example London",
                    required = false
            )
            String destination,

            @ToolParam(
                    description = "Maximum acceptable flight price",
                    required = false
            )
            Double maxPrice,

            @ToolParam(
                    description = "Departure date in YYYY-MM-DD format",
                    required = false
            )
            String departureDate

    ) {

        LocalDate date = departureDate == null || departureDate.isBlank()
                ? null
                : LocalDate.parse(departureDate);

        return flightBookingService.findAvailableFlights()
                .stream()
                .filter(flight ->
                        destination == null
                                || destination.isBlank()
                                || flight.destination()
                                .toLowerCase(Locale.ROOT)
                                .contains(destination.trim()
                                        .toLowerCase(Locale.ROOT))
                )
                .filter(flight ->
                        maxPrice == null
                                || flight.price() <= maxPrice
                )
                .filter(flight ->
                        date == null
                                || flight.departureTime()
                                .toLocalDate()
                                .equals(date)
                )
                .toList();
    }

    @Tool(description = """
            Retrieve existing flight bookings associated with
            the passenger's email address.
            Use this tool when the user wants to view their bookings
            or identify an existing booking before cancellation.
            """)
    public List<FlightBookingDTO> getMyBookings(

            @ToolParam(
                    description = "Passenger email address associated with the bookings"
            )
            String email

    ) {
        return flightBookingService.findBookingsByEmail(email.trim());
    }
}
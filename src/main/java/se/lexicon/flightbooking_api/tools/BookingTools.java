package se.lexicon.flightbooking_api.tools;

import jakarta.validation.Validator;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;
import se.lexicon.flightbooking_api.dto.BookFlightRequestDTO;
import se.lexicon.flightbooking_api.dto.FlightBookingDTO;
import se.lexicon.flightbooking_api.exception.FlightBookingException;
import se.lexicon.flightbooking_api.exception.ResourceNotFoundException;
import se.lexicon.flightbooking_api.service.FlightBookingService;

import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class BookingTools {

    private final FlightBookingService flightBookingService;
    private final Validator validator;

    @Tool(description = """
            Book an available flight for a passenger.
            Only use this tool after the user has explicitly
            confirmed the booking details.
            Requires the flight ID, passenger name and passenger email.
            """)
    public BookingResult bookFlight(

            @ToolParam(description = "Unique database ID of the flight")
            Long flightId,

            @ToolParam(description = "Full name of the passenger")
            String passengerName,

            @ToolParam(description = "Email address of the passenger")
            String passengerEmail

    ) {

        if (flightId == null || flightId <= 0) {
            return new BookingResult(
                    false,
                    "A valid flight ID is required.",
                    null
            );
        }

        BookFlightRequestDTO request = new BookFlightRequestDTO(
                passengerName,
                passengerEmail
        );

        var violations = validator.validate(request);

        if (!violations.isEmpty()) {
            String errors = violations.stream()
                    .map(violation -> violation.getMessage())
                    .collect(Collectors.joining("; "));

            return new BookingResult(false, errors, null);
        }

        try {
            FlightBookingDTO booking =
                    flightBookingService.bookFlight(flightId, request);

            return new BookingResult(
                    true,
                    "Flight successfully booked.",
                    booking
            );

        } catch (FlightBookingException | ResourceNotFoundException e) {
            return new BookingResult(false, e.getMessage(), null);
        }
    }

    @Tool(description = """
            Cancel an existing flight booking.
            Only use this tool after the user has explicitly
            confirmed the cancellation.
            Requires the flight ID and the passenger email
            associated with the booking.
            """)
    public CancellationResult cancelBooking(

            @ToolParam(description = "Unique database ID of the booked flight")
            Long flightId,

            @ToolParam(description = "Passenger email associated with the booking")
            String passengerEmail

    ) {

        if (flightId == null || flightId <= 0) {
            return new CancellationResult(
                    false,
                    "A valid flight ID is required."
            );
        }

        if (passengerEmail == null || passengerEmail.isBlank()) {
            return new CancellationResult(
                    false,
                    "Passenger email is required."
            );
        }

        var violations = validator.validateValue(
                BookFlightRequestDTO.class,
                "passengerEmail",
                passengerEmail
        );

        if (!violations.isEmpty()) {
            String errors = violations.stream()
                    .map(violation -> violation.getMessage())
                    .collect(Collectors.joining("; "));

            return new CancellationResult(false, errors);
        }

        try {
            flightBookingService.cancelFlight(
                    flightId,
                    passengerEmail
            );

            return new CancellationResult(
                    true,
                    "Booking successfully cancelled."
            );

        } catch (FlightBookingException | ResourceNotFoundException e) {
            return new CancellationResult(false, e.getMessage());
        }
    }

    public record BookingResult(
            boolean success,
            String message,
            FlightBookingDTO booking
    ) {}

    public record CancellationResult(
            boolean success,
            String message
    ) {}
}
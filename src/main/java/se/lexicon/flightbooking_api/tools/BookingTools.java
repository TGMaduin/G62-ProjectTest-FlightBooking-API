package se.lexicon.flightbooking_api.tools;

import jakarta.validation.Validator;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;
import se.lexicon.flightbooking_api.dto.BookFlightRequestDTO;
import se.lexicon.flightbooking_api.model.ActionType;
import se.lexicon.flightbooking_api.model.PendingAction;
import se.lexicon.flightbooking_api.service.FlightBookingService;
import se.lexicon.flightbooking_api.service.PendingActionService;

import java.time.Instant;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class BookingTools {

    private final FlightBookingService flightBookingService;
    private final PendingActionService pendingActionService;
    private final Validator validator;

    @Tool(description = """
            Prepare a flight booking for user confirmation.
            This tool does not execute the booking.
            Requires the flight ID, passenger name and passenger email.
            """)
    public PreparationResult prepareBooking(

            @ToolParam(description = "Unique database ID of the flight")
            Long flightId,

            @ToolParam(description = "Full name of the passenger")
            String passengerName,

            @ToolParam(description = "Passenger email address")
            String passengerEmail,

            ToolContext toolContext

    ) {

        if (flightId == null || flightId <= 0) {
            return new PreparationResult(
                    false,
                    "A valid flight ID is required."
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

            return new PreparationResult(false, errors);
        }

        var selectedFlight = flightBookingService.findAvailableFlights()
                .stream()
                .filter(flight -> flight.id().equals(flightId))
                .findFirst();

        if (selectedFlight.isEmpty()) {
            return new PreparationResult(
                    false,
                    "The selected flight is not available."
            );
        }

        var flight = selectedFlight.get();

        PendingAction action = new PendingAction(
                ActionType.BOOK_FLIGHT,
                flight.id(),
                flight.flightNumber(),
                flight.destination(),
                flight.departureTime(),
                flight.price(),
                passengerName,
                passengerEmail,
                Instant.now()
        );

        pendingActionService.save(
                getSessionId(toolContext),
                action
        );

        return new PreparationResult(
                true,
                "Booking prepared. User confirmation is required."
        );
    }

    @Tool(description = """
            Prepare a booking cancellation for user confirmation.
            This tool does not cancel the booking.
            Requires the flight ID and passenger email.
            """)
    public PreparationResult prepareCancellation(

            @ToolParam(description = "Unique database ID of the booked flight")
            Long flightId,

            @ToolParam(description = "Passenger email associated with the booking")
            String passengerEmail,

            ToolContext toolContext

    ) {

        if (flightId == null || flightId <= 0) {
            return new PreparationResult(
                    false,
                    "A valid flight ID is required."
            );
        }

        if (passengerEmail == null || passengerEmail.isBlank()) {
            return new PreparationResult(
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

            return new PreparationResult(false, errors);
        }

        var selectedBooking =
                flightBookingService.findBookingsByEmail(passengerEmail)
                        .stream()
                        .filter(booking -> booking.id().equals(flightId))
                        .findFirst();

        if (selectedBooking.isEmpty()) {
            return new PreparationResult(
                    false,
                    "No matching booking was found."
            );
        }

        var booking = selectedBooking.get();

        PendingAction action = new PendingAction(
                ActionType.CANCEL_BOOKING,
                booking.id(),
                booking.flightNumber(),
                booking.destination(),
                booking.departureTime(),
                booking.price(),
                booking.passengerName(),
                passengerEmail,
                Instant.now()
        );

        pendingActionService.save(
                getSessionId(toolContext),
                action
        );

        return new PreparationResult(
                true,
                "Cancellation prepared. User confirmation is required."
        );
    }

    private String getSessionId(ToolContext toolContext) {

        Object sessionId = toolContext.getContext().get("sessionId");

        if (!(sessionId instanceof String id) || id.isBlank()) {
            throw new IllegalStateException("Session ID is missing.");
        }

        return id;
    }

    public record PreparationResult(
            boolean success,
            String message
    ) {}
}
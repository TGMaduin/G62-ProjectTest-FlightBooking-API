package se.lexicon.flightbooking_api.service;

import lombok.RequiredArgsConstructor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.stereotype.Service;
import se.lexicon.flightbooking_api.dto.BookFlightRequestDTO;
import se.lexicon.flightbooking_api.dto.ConfirmationRequestDTO;
import se.lexicon.flightbooking_api.dto.ConfirmationResponseDTO;
import se.lexicon.flightbooking_api.exception.FlightBookingException;
import se.lexicon.flightbooking_api.exception.ResourceNotFoundException;
import se.lexicon.flightbooking_api.model.PendingAction;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class ConfirmationService {

    private final PendingActionService pendingActionService;
    private final FlightBookingService flightBookingService;
    private final ChatMemory chatMemory;

    public ConfirmationResponseDTO confirm(
            ConfirmationRequestDTO request
    ) {

        String sessionId = request.sessionId();

        var pendingAction = pendingActionService.consume(
                sessionId,
                request.actionId()
        );

        if (pendingAction.isEmpty()) {
            return new ConfirmationResponseDTO(
                    sessionId,
                    false,
                    "No matching pending action found. "
                            + "It may have expired or been replaced."
            );
        }

        PendingAction action = pendingAction.get();

        if (!Boolean.TRUE.equals(request.confirmed())) {

            String message =
                    "The pending action was declined. No changes were made.";

            updateMemory(sessionId, action, false, message);

            return new ConfirmationResponseDTO(
                    sessionId,
                    true,
                    message
            );
        }

        try {

            validateCurrentState(action);

            String message = execute(action);

            updateMemory(sessionId, action, true, message);

            return new ConfirmationResponseDTO(
                    sessionId,
                    true,
                    message
            );

        } catch (FlightBookingException | ResourceNotFoundException e) {

            String message = "Operation failed: " + e.getMessage();

            updateMemory(sessionId, action, true, message);

            return new ConfirmationResponseDTO(
                    sessionId,
                    false,
                    message
            );
        }
    }

    private void validateCurrentState(PendingAction action) {

        switch (action.type()) {

            case BOOK_FLIGHT -> {

                var flight = flightBookingService.findAvailableFlights()
                        .stream()
                        .filter(item ->
                                item.id().equals(action.flightId()))
                        .findFirst()
                        .orElseThrow(() -> new FlightBookingException(
                                "The selected flight is no longer available."
                        ));

                validateFlightDetails(
                        action,
                        flight.flightNumber(),
                        flight.destination(),
                        flight.departureTime(),
                        flight.price()
                );
            }

            case CANCEL_BOOKING -> {

                var booking = flightBookingService
                        .findBookingsByEmail(action.passengerEmail())
                        .stream()
                        .filter(item ->
                                item.id().equals(action.flightId()))
                        .findFirst()
                        .orElseThrow(() -> new FlightBookingException(
                                "The selected booking no longer exists."
                        ));

                validateFlightDetails(
                        action,
                        booking.flightNumber(),
                        booking.destination(),
                        booking.departureTime(),
                        booking.price()
                );

                if (!Objects.equals(
                        action.passengerName(),
                        booking.passengerName()
                )) {
                    throw new FlightBookingException(
                            "The passenger details have changed. "
                                    + "Please prepare a new cancellation."
                    );
                }
            }
        }
    }

    private void validateFlightDetails(
            PendingAction action,
            String flightNumber,
            String destination,
            LocalDateTime departureTime,
            Double price
    ) {

        boolean detailsMatch =
                Objects.equals(action.flightNumber(), flightNumber)
                        && Objects.equals(action.destination(), destination)
                        && Objects.equals(action.departureTime(), departureTime)
                        && Objects.equals(action.price(), price);

        if (!detailsMatch) {
            throw new FlightBookingException(
                    "The flight details have changed. "
                            + "Please review the updated information "
                            + "and prepare a new action."
            );
        }
    }

    private String execute(PendingAction action) {

        return switch (action.type()) {

            case BOOK_FLIGHT -> {

                BookFlightRequestDTO bookingRequest =
                        new BookFlightRequestDTO(
                                action.passengerName(),
                                action.passengerEmail()
                        );

                flightBookingService.bookFlight(
                        action.flightId(),
                        bookingRequest
                );

                yield "Flight successfully booked.";
            }

            case CANCEL_BOOKING -> {

                flightBookingService.cancelFlight(
                        action.flightId(),
                        action.passengerEmail()
                );

                yield "Booking successfully cancelled.";
            }
        };
    }

    private void updateMemory(
            String sessionId,
            PendingAction action,
            boolean confirmed,
            String result
    ) {

        String decision = confirmed
                ? "The user confirmed"
                : "The user declined";

        String actionDescription = switch (action.type()) {
            case BOOK_FLIGHT -> "the flight booking";
            case CANCEL_BOOKING -> "the booking cancellation";
        };

        String context = "%s %s for flight %s (ID: %s) to %s."
                .formatted(
                        decision,
                        actionDescription,
                        action.flightNumber(),
                        action.flightId(),
                        action.destination()
                );

        chatMemory.add(
                sessionId,
                List.of(
                        new UserMessage(context),
                        new AssistantMessage(result)
                )
        );
    }
}
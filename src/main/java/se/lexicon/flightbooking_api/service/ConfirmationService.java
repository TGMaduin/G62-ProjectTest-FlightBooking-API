package se.lexicon.flightbooking_api.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import se.lexicon.flightbooking_api.dto.ConfirmationRequestDTO;
import se.lexicon.flightbooking_api.dto.ConfirmationResponseDTO;
import se.lexicon.flightbooking_api.dto.PendingActionDTO;
import se.lexicon.flightbooking_api.dto.booking.BookingDTO;
import se.lexicon.flightbooking_api.model.PendingAction;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class ConfirmationService {

    private final PendingActionService pendingActionService;
    private final BookingService bookingService;
    private final ChatMemory chatMemory;
    private final SessionLockService sessionLockService;

    public ConfirmationResponseDTO confirm(ConfirmationRequestDTO request) {
        return sessionLockService.execute(
                request.sessionId(), () -> handleConfirmation(request)
        );
    }

    private ConfirmationResponseDTO handleConfirmation(ConfirmationRequestDTO request) {

        String sessionId = request.sessionId();

        // Consume once: the same action ID cannot be replayed.
        var pendingAction = pendingActionService.consume(sessionId, request.actionId());

        if (pendingAction.isEmpty()) {
            return new ConfirmationResponseDTO(
                    sessionId, false,
                    "No matching pending action found. It may have expired or been replaced.",
                    null
            );
        }

        PendingAction action = pendingAction.get();

        if (!Boolean.TRUE.equals(request.confirmed())) {
            String message = "The pending action was declined. No changes were made.";
            updateMemory(sessionId, action, false, message);
            return new ConfirmationResponseDTO(sessionId, true, message, null);
        }

        BookingDTO result;

        try {
            // BookingService starts its own READ_COMMITTED write transaction,
            // takes the cabin lock and validates current state/price/availability.
            result = switch (action.type()) {
                case BOOK_FLIGHT -> bookingService.createBooking(action.bookingRequest());
                case CANCEL_BOOKING -> bookingService.cancelBooking(
                        action.cancellation().bookingReference(),
                        action.cancellation().contactEmail()
                );
            };
        } catch (ResponseStatusException e) {
            String message = "Operation failed: " + e.getReason();
            updateMemory(sessionId, action, true, message);
            return new ConfirmationResponseDTO(sessionId, false, message, null);
        }

        String message = switch (action.type()) {
            case BOOK_FLIGHT -> "Booking confirmed. Reference: " + result.bookingReference();
            case CANCEL_BOOKING -> "Booking " + result.bookingReference() + " is cancelled.";
        };

        // This is executed after BookingService has returned from its transaction.
        updateMemory(sessionId, action, true, message);
        return new ConfirmationResponseDTO(sessionId, true, message, result);
    }

    private void updateMemory(
            String sessionId,
            PendingAction action,
            boolean confirmed,
            String result
    ) {
        var preview = PendingActionDTO.from(action);
        String context = (confirmed ? "User confirmed" : "User declined")
                + " through the confirmation interface: " + action.type()
                + " for flight " + preview.flightNumber()
                + " (" + preview.departureAirport().iataCode()
                + " -> " + preview.arrivalAirport().iataCode() + ")"
                + ", cabin " + preview.cabinClass()
                + ", passengers " + preview.passengerCount()
                + ", total " + preview.totalPrice() + " " + preview.currency() + ".";

        try {
            chatMemory.add(sessionId, List.of(
                    new UserMessage(context),
                    new AssistantMessage("Backend confirmation result: " + result)
            ));
        } catch (RuntimeException e) {
            // Failure to update memory must not hide a successful database operation.
            log.warn("Could not record confirmation result in chat memory.");
        }
    }
}
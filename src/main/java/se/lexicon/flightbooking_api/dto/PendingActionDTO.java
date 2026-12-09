package se.lexicon.flightbooking_api.dto;

import se.lexicon.flightbooking_api.model.ActionType;
import se.lexicon.flightbooking_api.model.PendingAction;

import java.time.LocalDateTime;
import java.util.UUID;

public record PendingActionDTO(
        UUID actionId,
        ActionType type,
        Long flightId,
        String flightNumber,
        String destination,
        LocalDateTime departureTime,
        Double price,
        String passengerName,
        String passengerEmail
) {

    public static PendingActionDTO from(PendingAction action) {

        return new PendingActionDTO(
                action.actionId(),
                action.type(),
                action.flightId(),
                action.flightNumber(),
                action.destination(),
                action.departureTime(),
                action.price(),
                action.passengerName(),
                action.passengerEmail()
        );
    }
}
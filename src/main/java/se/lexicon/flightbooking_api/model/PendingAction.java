package se.lexicon.flightbooking_api.model;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.UUID;

public record PendingAction(
        UUID actionId,
        ActionType type,
        Long flightId,
        String flightNumber,
        String destination,
        LocalDateTime departureTime,
        Double price,
        String passengerName,
        String passengerEmail,
        Instant createdAt
) {

    public PendingAction(
            ActionType type,
            Long flightId,
            String flightNumber,
            String destination,
            LocalDateTime departureTime,
            Double price,
            String passengerName,
            String passengerEmail,
            Instant createdAt
    ) {
        this(
                UUID.randomUUID(),
                type,
                flightId,
                flightNumber,
                destination,
                departureTime,
                price,
                passengerName,
                passengerEmail,
                createdAt
        );
    }
}
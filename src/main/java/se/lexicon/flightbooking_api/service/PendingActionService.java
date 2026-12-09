package se.lexicon.flightbooking_api.service;

import org.springframework.stereotype.Service;
import se.lexicon.flightbooking_api.model.PendingAction;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class PendingActionService {

    private static final Duration EXPIRATION_TIME =
            Duration.ofMinutes(5);

    private final Map<String, PendingAction> pendingActions =
            new ConcurrentHashMap<>();

    public void save(String sessionId, PendingAction action) {
        removeExpiredActions();
        pendingActions.put(sessionId, action);
    }

    public Optional<PendingAction> get(String sessionId) {
        removeExpiredActions();

        return Optional.ofNullable(
                pendingActions.get(sessionId)
        );
    }

    public Optional<PendingAction> consume(
            String sessionId,
            UUID actionId
    ) {

        PendingAction action = pendingActions.get(sessionId);

        if (action == null || !action.actionId().equals(actionId)) {
            return Optional.empty();
        }

        if (isExpired(action)) {
            pendingActions.remove(sessionId, action);
            return Optional.empty();
        }

        if (!pendingActions.remove(sessionId, action)) {
            return Optional.empty();
        }

        return Optional.of(action);
    }

    public void clear(String sessionId) {
        pendingActions.remove(sessionId);
    }

    public boolean hasPendingAction(String sessionId) {
        return get(sessionId).isPresent();
    }

    private boolean isExpired(PendingAction action) {
        return !Instant.now().isBefore(
                action.createdAt().plus(EXPIRATION_TIME)
        );
    }

    private void removeExpiredActions() {
        pendingActions.entrySet().removeIf(
                entry -> isExpired(entry.getValue())
        );
    }
}
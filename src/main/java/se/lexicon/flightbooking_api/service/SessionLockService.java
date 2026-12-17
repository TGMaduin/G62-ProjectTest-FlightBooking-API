package se.lexicon.flightbooking_api.service;

import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.function.Supplier;

/**
 * Serializes chat and confirmation operations for the same session.
 * A fixed number of locks avoids retaining an unbounded lock per session.
 */
@Service
public class SessionLockService {

    private final Object[] locks = new Object[64];

    public SessionLockService() {
        Arrays.setAll(locks, index -> new Object());
    }

    public <T> T execute(String sessionId, Supplier<T> operation) {
        int index = Math.floorMod(sessionId.hashCode(), locks.length);
        synchronized (locks[index]) {
            return operation.get();
        }
    }
}
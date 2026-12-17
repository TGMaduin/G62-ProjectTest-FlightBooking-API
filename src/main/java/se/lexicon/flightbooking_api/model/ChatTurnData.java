package se.lexicon.flightbooking_api.model;

import org.springframework.ai.chat.model.ToolContext;
import se.lexicon.flightbooking_api.dto.booking.BookingDTO;
import se.lexicon.flightbooking_api.dto.flight.FlightDetailsDTO;
import se.lexicon.flightbooking_api.dto.flight.FlightSearchResponseDTO;

import java.util.List;

/**
 * Created once per chat request and passed through ToolContext.
 * Tool results are returned directly to the UI, not reconstructed by the model.
 */
public class ChatTurnData {

    public static final String CONTEXT_KEY = "turnData";

    private volatile FlightSearchResponseDTO flightSearch;
    private volatile FlightDetailsDTO flightDetails;
    private volatile List<BookingDTO> bookings;

    private PendingAction pendingAction;
    private boolean conflictingActions;

    public static ChatTurnData from(ToolContext context) {
        if (context == null ||
                !(context.getContext().get(CONTEXT_KEY) instanceof ChatTurnData data)) {
            throw new IllegalStateException("Chat turn context is missing.");
        }
        return data;
    }

    public FlightSearchResponseDTO getFlightSearch() {
        return flightSearch;
    }

    public void setFlightSearch(FlightSearchResponseDTO flightSearch) {
        this.flightSearch = flightSearch;
    }

    public FlightDetailsDTO getFlightDetails() {
        return flightDetails;
    }

    public void setFlightDetails(FlightDetailsDTO flightDetails) {
        this.flightDetails = flightDetails;
    }

    public List<BookingDTO> getBookings() {
        return bookings;
    }

    public void setBookings(List<BookingDTO> bookings) {
        this.bookings = bookings == null ? null : List.copyOf(bookings);
    }

    public synchronized boolean prepare(PendingAction action) {
        if (pendingAction != null || conflictingActions) {
            pendingAction = null;
            conflictingActions = true;
            return false;
        }
        pendingAction = action;
        return true;
    }

    public synchronized PendingAction getPendingAction() {
        return pendingAction;
    }

    public synchronized boolean hasConflictingActions() {
        return conflictingActions;
    }
}
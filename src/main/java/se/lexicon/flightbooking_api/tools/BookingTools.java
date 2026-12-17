package se.lexicon.flightbooking_api.tools;

import jakarta.validation.Validator;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import se.lexicon.flightbooking_api.dto.PendingActionDTO;
import se.lexicon.flightbooking_api.dto.booking.BookingRequestDTO;
import se.lexicon.flightbooking_api.enums.BookingStatus;
import se.lexicon.flightbooking_api.model.ChatTurnData;
import se.lexicon.flightbooking_api.model.PendingAction;
import se.lexicon.flightbooking_api.model.ToolResult;
import se.lexicon.flightbooking_api.service.BookingService;
import se.lexicon.flightbooking_api.service.FlightService;

import java.util.Locale;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class BookingTools {

    private final FlightService flightService;
    private final BookingService bookingService;
    private final Validator validator;

    @Tool(description = """
            Prepare exactly one booking without changing the database.
            Requires the actual selected flight ID AND flight cabin ID,
            passenger count, contact name and email confirmed or provided by the user.
            Reads the current price from the database, not the model.
            The user must review this snapshot and use the confirmation button.
            """)
    public ToolResult<PendingActionDTO> prepareBooking(
            @ToolParam(description = "Unique flight database ID")
            Long flightId,
            @ToolParam(description = "Unique flight cabin database ID")
            Long flightCabinId,
            @ToolParam(description = "Number of passengers, from 1 to 50")
            Integer passengerCount,
            @ToolParam(description = "Contact person's full name as supplied by the user")
            String contactName,
            @ToolParam(description = "Contact person's email as supplied by the user")
            String contactEmail,
            ToolContext toolContext
    ) {
        ChatTurnData turn = ChatTurnData.from(toolContext);

        if (flightId == null || flightId <= 0 ||
                flightCabinId == null || flightCabinId <= 0 ||
                passengerCount == null || passengerCount < 1 || passengerCount > 50) {
            return ToolResult.error("Valid flight, cabin and passenger count are required.");
        }

        try {
            var flight = flightService.findById(flightId, passengerCount);
            var cabin = flight.cabins().stream()
                    .filter(item -> item.flightCabinId().equals(flightCabinId))
                    .findFirst();

            if (cabin.isEmpty()) {
                return ToolResult.error("The cabin does not belong to this flight.");
            }

            if (!cabin.get().bookable()) {
                return ToolResult.error("The selected flight or cabin is not bookable for this group.");
            }

            var request = new BookingRequestDTO(
                    flightCabinId, passengerCount,
                    contactName == null ? null : contactName.strip(),
                    contactEmail == null ? null : contactEmail.strip().toLowerCase(Locale.ROOT),
                    cabin.get().pricePerPassenger()
            );

            var violations = validator.validate(request);
            if (!violations.isEmpty()) {
                return ToolResult.error(violations.stream()
                        .map(v -> v.getPropertyPath() + ": " + v.getMessage())
                        .sorted()
                        .collect(Collectors.joining("; ")));
            }

            PendingAction action = PendingAction.forBooking(request, flight, cabin.get());
            return prepare(turn, action);
        } catch (ResponseStatusException e) {
            return ToolResult.error(e.getReason());
        }
    }

    @Tool(description = """
            Prepare cancellation of one specific existing booking without changing the database.
            Requires the real six-character booking reference and contact email.
            Do not use a flight ID in place of a booking reference.
            The user must review the cancellation and confirm it separately.
            """)
    public ToolResult<PendingActionDTO> prepareCancellation(
            @ToolParam(description = "Actual six-character booking reference")
            String bookingReference,
            @ToolParam(description = "Contact email associated with the booking")
            String contactEmail,
            ToolContext toolContext
    ) {
        ChatTurnData turn = ChatTurnData.from(toolContext);

        try {
            var booking = bookingService.findByReference(bookingReference, contactEmail);

            if (booking.status() != BookingStatus.CONFIRMED || !booking.cancellable()) {
                return ToolResult.error("This booking can no longer be cancelled.");
            }

            return prepare(turn, PendingAction.forCancellation(booking));

        } catch (ResponseStatusException e) {
            return ToolResult.error(e.getReason());
        }
    }

    private ToolResult<PendingActionDTO> prepare(ChatTurnData turn, PendingAction action) {

        if (!turn.prepare(action)) {
            return ToolResult.error(
                    "Multiple pending actions are not supported. "
                            + "Ask which single action the user wants."
            );
        }

        return ToolResult.ok(
                "Prepared only. Explicit user confirmation is still required.",
                PendingActionDTO.from(action)
        );
    }
}
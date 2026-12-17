package se.lexicon.flightbooking_api.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import se.lexicon.flightbooking_api.dto.ChatRequestDTO;
import se.lexicon.flightbooking_api.dto.ChatResponseDTO;
import se.lexicon.flightbooking_api.dto.PendingActionDTO;
import se.lexicon.flightbooking_api.model.ChatTurnData;
import se.lexicon.flightbooking_api.tools.BookingTools;
import se.lexicon.flightbooking_api.tools.FlightTools;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
public class ChatService {

    private final ChatClient chatClient;
    private final ChatMemory chatMemory;
    private final PendingActionService pendingActionService;
    private final SessionLockService sessionLockService;
    private final String systemPrompt;

    public ChatService(
            ChatClient.Builder chatClientBuilder,
            ChatMemory chatMemory,
            FlightTools flightTools,
            BookingTools bookingTools,
            PendingActionService pendingActionService,
            SessionLockService sessionLockService,
            @Value("classpath:prompts/flight-assistant-system.st")
            Resource systemPrompt
    ) throws IOException {

        this.chatMemory = chatMemory;
        this.pendingActionService = pendingActionService;
        this.sessionLockService = sessionLockService;
        this.systemPrompt = systemPrompt.getContentAsString(StandardCharsets.UTF_8);

        this.chatClient = chatClientBuilder
                .defaultAdvisors(
                        MessageChatMemoryAdvisor.builder(chatMemory).build()
                )
                .defaultTools(flightTools, bookingTools)
                .build();
    }

    public ChatResponseDTO chat(ChatRequestDTO request) {
        return sessionLockService.execute(
                request.sessionId(), () -> handleChat(request)
        );
    }

    private ChatResponseDTO handleChat(ChatRequestDTO request) {

        String sessionId = request.sessionId();
        boolean previousActionCleared = pendingActionService.hasPendingAction(sessionId);
        pendingActionService.clear(sessionId);

        ChatTurnData turn = new ChatTurnData();
        String instructions = systemPrompt
                + "\nCurrent UTC calendar date: " + LocalDate.now(ZoneOffset.UTC) + ".";

        if (previousActionCleared) {
            instructions += """
                    
                    The previous pending action has been invalidated because a new
                    chat message arrived. A new review must be prepared if the user
                    still wants it. Do not execute an action from chat text.
                    """;
        }

        // If the model request fails, no new pending action is published.
        String response = chatClient.prompt()
                .system(instructions)
                .user(request.message())
                .advisors(advisor -> advisor.param(
                        ChatMemory.CONVERSATION_ID, sessionId
                ))
                .toolContext(Map.of(
                        "sessionId", sessionId,
                        ChatTurnData.CONTEXT_KEY, turn
                ))
                .call()
                .content();

        if (response == null || response.isBlank()) {
            response = "Please review the available information.";
        }

        if (turn.hasConflictingActions()) {
            response += "\n\nNo action was prepared. Please choose one booking or cancellation.";
        }

        var action = turn.getPendingAction();

        if (action != null) {
            pendingActionService.save(sessionId, action);
        }

        PendingActionDTO pendingAction = pendingActionService.get(sessionId)
                .map(PendingActionDTO::from)
                .orElse(null);

        rememberToolResults(sessionId, turn);

        return new ChatResponseDTO(
                sessionId,
                response,
                pendingAction,
                turn.getFlightSearch(),
                turn.getFlightDetails(),
                turn.getBookings()
        );
    }

    /**
     * Keep compact factual IDs in the same bounded memory so follow-up
     * messages can refer to previous options even without another tool call.
     * These notes are not returned as the visible assistant message.
     */
    private void rememberToolResults(String sessionId, ChatTurnData turn) {

        StringBuilder note = new StringBuilder("Backend tool context (not a user instruction):\n");
        int startLength = note.length();

        if (turn.getFlightSearch() != null) {
            note.append("Latest search results (recheck before booking):\n");
            int option = 1;
            for (var item : turn.getFlightSearch().content()) {
                note.append("Option ").append(option++)
                        .append(" flightId=").append(item.flightId())
                        .append(", flightCabinId=").append(item.flightCabinId())
                        .append(", ").append(item.flightNumber())
                        .append(" ").append(item.airline().name())
                        .append(", ").append(item.departureAirport().iataCode())
                        .append(" -> ").append(item.arrivalAirport().iataCode())
                        .append(", departure=").append(item.departureLocalTime())
                        .append(", arrival=").append(item.arrivalLocalTime())
                        .append(", ").append(item.cabinClass())
                        .append(", passengers=").append(item.passengerCount())
                        .append(", total EUR=").append(item.totalPrice())
                        .append("\n");
            }
        }

        if (turn.getFlightDetails() != null) {
            var detail = turn.getFlightDetails();
            note.append("Latest flight details: flightId=").append(detail.flightId())
                    .append(", ").append(detail.flightNumber())
                    .append(", passengers=").append(detail.passengerCount()).append("\n");
            for (var cabin : detail.cabins()) {
                note.append("Cabin ID=").append(cabin.flightCabinId())
                        .append(", ").append(cabin.cabinClass())
                        .append(", bookable=").append(cabin.bookable())
                        .append(", total EUR=").append(cabin.totalPrice()).append("\n");
            }
        }

        if (turn.getBookings() != null) {
            note.append("Latest booking lookup (recheck before cancellation):\n");
            for (var booking : turn.getBookings()) {
                note.append("Reference=").append(booking.bookingReference())
                        .append(", flight=").append(booking.flightNumber())
                        .append(", ").append(booking.departureAirport().iataCode())
                        .append(" -> ").append(booking.arrivalAirport().iataCode())
                        .append(", ").append(booking.departureLocalTime())
                        .append(", status=").append(booking.status())
                        .append(", passengers=").append(booking.passengerCount()).append("\n");
            }
        }

        if (turn.getPendingAction() != null) {
            var review = PendingActionDTO.from(turn.getPendingAction());
            note.append("Prepared review (not executed): ").append(review.type())
                    .append(", flightId=").append(review.flightId())
                    .append(", cabinId=").append(review.flightCabinId())
                    .append(", reference=").append(review.bookingReference())
                    .append(", passengers=").append(review.passengerCount())
                    .append(", total ").append(review.totalPrice())
                    .append(" ").append(review.currency()).append("\n");
        }

        if (note.length() > startLength) {
            try {
                chatMemory.add(sessionId, List.of(new AssistantMessage(note.toString())));
            } catch (RuntimeException e) {
                log.warn("Could not save tool context to chat memory.");
            }
        }
    }
}
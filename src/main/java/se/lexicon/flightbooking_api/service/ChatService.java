package se.lexicon.flightbooking_api.service;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import se.lexicon.flightbooking_api.dto.ChatRequestDTO;
import se.lexicon.flightbooking_api.dto.ChatResponseDTO;
import se.lexicon.flightbooking_api.dto.PendingActionDTO;
import se.lexicon.flightbooking_api.tools.BookingTools;
import se.lexicon.flightbooking_api.tools.FlightTools;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;

@Service
public class ChatService {

    private final ChatClient chatClient;
    private final PendingActionService pendingActionService;
    private final String systemPrompt;

    public ChatService(
            ChatClient.Builder chatClientBuilder,
            ChatMemory chatMemory,
            FlightTools flightTools,
            BookingTools bookingTools,
            PendingActionService pendingActionService,
            @Value("classpath:prompts/flight-assistant-system.st")
            Resource systemPrompt
    ) throws IOException {

        this.pendingActionService = pendingActionService;
        this.systemPrompt =
                systemPrompt.getContentAsString(StandardCharsets.UTF_8);

        this.chatClient = chatClientBuilder
                .defaultAdvisors(
                        MessageChatMemoryAdvisor.builder(chatMemory).build()
                )
                .defaultTools(flightTools, bookingTools)
                .build();
    }

    public ChatResponseDTO chat(ChatRequestDTO request) {

        String sessionId = request.sessionId();

        boolean previousActionCleared =
                pendingActionService.hasPendingAction(sessionId);

        pendingActionService.clear(sessionId);

        String instructions = systemPrompt;

        if (previousActionCleared) {
            instructions += """

                    The previous pending action has been invalidated
                    because the user sent a new chat message.
                    Prepare a new action if the user still wants
                    to proceed.
                    """;
        }

        String response = chatClient.prompt()
                .system(instructions)
                .user(request.message())
                .advisors(advisor -> advisor.param(
                        ChatMemory.CONVERSATION_ID,
                        sessionId
                ))
                .toolContext(Map.of(
                        "sessionId", sessionId
                ))
                .call()
                .content();

        PendingActionDTO pendingAction =
                pendingActionService.get(sessionId)
                        .map(PendingActionDTO::from)
                        .orElse(null);

        return new ChatResponseDTO(
                sessionId,
                response,
                pendingAction
        );
    }
}
package se.lexicon.flightbooking_api.service;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import se.lexicon.flightbooking_api.dto.ChatRequestDTO;
import se.lexicon.flightbooking_api.dto.ChatResponseDTO;
import se.lexicon.flightbooking_api.tools.BookingTools;
import se.lexicon.flightbooking_api.tools.FlightTools;

@Service
public class ChatService {

    private final ChatClient chatClient;

    public ChatService(
            ChatClient.Builder chatClientBuilder,
            ChatMemory chatMemory,
            FlightTools flightTools,
            BookingTools bookingTools,
            @Value("classpath:prompts/flight-assistant-system.st")
            Resource systemPrompt
    ) {
        this.chatClient = chatClientBuilder
                .defaultSystem(systemPrompt)
                .defaultAdvisors(
                        MessageChatMemoryAdvisor.builder(chatMemory).build()
                )
                .defaultTools(flightTools, bookingTools)
                .build();
    }

    public ChatResponseDTO chat(ChatRequestDTO request) {

        String response = chatClient.prompt()
                .user(request.message())
                .advisors(advisor -> advisor.param(
                        ChatMemory.CONVERSATION_ID,
                        request.sessionId()
                ))
                .call()
                .content();

        return new ChatResponseDTO(
                request.sessionId(),
                response
        );
    }
}
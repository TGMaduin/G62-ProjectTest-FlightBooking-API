package se.lexicon.flightbooking_api.service;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import se.lexicon.flightbooking_api.dto.ChatRequestDTO;
import se.lexicon.flightbooking_api.dto.ChatResponseDTO;

@Service
public class ChatService {

    private final ChatClient chatClient;

    public ChatService(
            ChatClient.Builder chatClientBuilder,
            @Value("classpath:prompts/flight-assistant-system.st")
            Resource systemPrompt
    ) {
        this.chatClient = chatClientBuilder
                .defaultSystem(systemPrompt)
                .build();
    }

    public ChatResponseDTO chat(ChatRequestDTO request) {

        String response = chatClient.prompt()
                .user(request.message())
                .call()
                .content();

        return new ChatResponseDTO(
                request.sessionId(),
                response
        );
    }
}
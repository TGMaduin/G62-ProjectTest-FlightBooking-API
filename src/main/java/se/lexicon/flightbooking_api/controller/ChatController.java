package se.lexicon.flightbooking_api.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import se.lexicon.flightbooking_api.dto.ChatRequestDTO;
import se.lexicon.flightbooking_api.dto.ChatResponseDTO;
import se.lexicon.flightbooking_api.service.ChatService;

@RestController
@RequestMapping("/api/chat")
@RequiredArgsConstructor
@Tag(
        name = "AI Flight Assistant",
        description = "AI-powered flight reservation assistant"
)
public class ChatController {

    private final ChatService chatService;

    @Operation(summary = "Send a message to the AI assistant")
    @PostMapping
    public ResponseEntity<ChatResponseDTO> chat(
            @Valid @RequestBody ChatRequestDTO request
    ) {
        return ResponseEntity.ok(chatService.chat(request));
    }
}
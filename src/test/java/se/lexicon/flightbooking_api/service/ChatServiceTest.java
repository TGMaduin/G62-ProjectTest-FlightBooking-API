package se.lexicon.flightbooking_api.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.core.io.ByteArrayResource;
import se.lexicon.flightbooking_api.dto.ChatRequestDTO;
import se.lexicon.flightbooking_api.model.ChatTurnData;
import se.lexicon.flightbooking_api.tools.BookingTools;
import se.lexicon.flightbooking_api.tools.FlightTools;

import java.nio.charset.StandardCharsets;
import java.util.Map;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.Mockito.*;
import static se.lexicon.flightbooking_api.AssistantTestData.*;

class ChatServiceTest {

    private static final String SESSION = "test-session";

    private PendingActionService pending;
    private ChatClient.ChatClientRequestSpec prompt;
    private ChatClient.CallResponseSpec callResponse;
    private ChatService service;

    @BeforeEach
    void setUp() throws Exception {
        pending = new PendingActionService();

        ChatClient.Builder builder = mock(ChatClient.Builder.class, RETURNS_SELF);
        ChatClient client = mock(ChatClient.class);
        prompt = mock(ChatClient.ChatClientRequestSpec.class, RETURNS_SELF);
        callResponse = mock(ChatClient.CallResponseSpec.class);

        when(builder.build()).thenReturn(client);
        when(client.prompt()).thenReturn(prompt);
        when(prompt.call()).thenReturn(callResponse);
        when(callResponse.content()).thenReturn("Here are your flight options.");

        service = new ChatService(
                builder, mock(ChatMemory.class),
                mock(FlightTools.class), mock(BookingTools.class),
                pending, new SessionLockService(),
                new ByteArrayResource("Test system prompt".getBytes(StandardCharsets.UTF_8))
        );
    }

    @Test
    void shouldReturnStructuredDataFromBackendToolContext() {
        var expected = searchResult();

        when(prompt.toolContext(anyMap())).thenAnswer(invocation -> {
            Map<String, Object> values = invocation.getArgument(0);
            ChatTurnData turn = (ChatTurnData) values.get(ChatTurnData.CONTEXT_KEY);
            turn.setFlightSearch(expected);
            return prompt;
        });

        var result = service.chat(new ChatRequestDTO(SESSION, "Find flights"));

        assertThat(result.sessionId()).isEqualTo(SESSION);
        assertThat(result.message()).isEqualTo("Here are your flight options.");
        assertThat(result.flightSearch()).isSameAs(expected);
        assertThat(result.pendingAction()).isNull();
        verify(callResponse).content();
    }

    @Test
    void shouldInvalidatePreviousPendingActionOnNewMessage() {
        pending.save(SESSION, action());

        var result = service.chat(new ChatRequestDTO(SESSION, "I changed my mind"));

        assertThat(result.pendingAction()).isNull();
        assertThat(pending.get(SESSION)).isEmpty();
    }

    @Test
    void shouldPublishPreparedActionOnlyAfterSuccessfulChat() {
        var prepared = action();
        when(prompt.toolContext(anyMap())).thenAnswer(invocation -> {
            Map<String, Object> values = invocation.getArgument(0);
            ChatTurnData turn = (ChatTurnData) values.get(ChatTurnData.CONTEXT_KEY);
            turn.prepare(prepared);
            return prompt;
        });

        var result = service.chat(new ChatRequestDTO(SESSION, "Prepare booking"));

        assertThat(result.pendingAction().actionId()).isEqualTo(prepared.actionId());
        assertThat(pending.get(SESSION)).contains(prepared);
    }

    @Test
    void shouldNotPublishPreparedActionWhenModelFails() {
        var prepared = action();
        when(prompt.toolContext(anyMap())).thenAnswer(invocation -> {
            Map<String, Object> values = invocation.getArgument(0);
            ChatTurnData turn = (ChatTurnData) values.get(ChatTurnData.CONTEXT_KEY);
            turn.prepare(prepared);
            return prompt;
        });
        when(callResponse.content()).thenThrow(new IllegalStateException("Model unavailable"));

        assertThatThrownBy(() -> service.chat(new ChatRequestDTO(SESSION, "Prepare booking")))
                .isInstanceOf(IllegalStateException.class);

        assertThat(pending.get(SESSION)).isEmpty();
    }
}
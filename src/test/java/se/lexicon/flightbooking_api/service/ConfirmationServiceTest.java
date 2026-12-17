package se.lexicon.flightbooking_api.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import se.lexicon.flightbooking_api.dto.ConfirmationRequestDTO;
import se.lexicon.flightbooking_api.enums.BookingStatus;
import se.lexicon.flightbooking_api.model.PendingAction;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;
import static se.lexicon.flightbooking_api.AssistantTestData.*;

class ConfirmationServiceTest {

    private static final String SESSION = "session-a";

    private PendingActionService pending;
    private BookingService bookingService;
    private ChatMemory memory;
    private ConfirmationService service;
    private PendingAction action;

    @BeforeEach
    void setUp() {
        pending = new PendingActionService();
        bookingService = mock(BookingService.class);
        memory = mock(ChatMemory.class);
        service = new ConfirmationService(pending, bookingService, memory, new SessionLockService());
        action = action();
        pending.save(SESSION, action);
    }

    @Test
    void shouldExecuteExactPreparedBookingAndReturnReference() {
        when(bookingService.createBooking(action.bookingRequest()))
                .thenReturn(booking(BookingStatus.CONFIRMED));

        var response = service.confirm(new ConfirmationRequestDTO(
                SESSION, action.actionId(), true
        ));

        assertThat(response.success()).isTrue();
        assertThat(response.booking().bookingReference()).isEqualTo(REFERENCE);
        verify(bookingService).createBooking(action.bookingRequest());
        assertThat(pending.get(SESSION)).isEmpty();
    }

    @Test
    void shouldNeverExecuteDeclinedAction() {
        var response = service.confirm(new ConfirmationRequestDTO(
                SESSION, action.actionId(), false
        ));

        assertThat(response.success()).isTrue();
        assertThat(response.booking()).isNull();
        assertThat(pending.get(SESSION)).isEmpty();
        verifyNoInteractions(bookingService);
    }

    @Test
    void shouldRejectWrongSessionAndKeepCorrectAction() {
        var response = service.confirm(new ConfirmationRequestDTO(
                "session-b", action.actionId(), true
        ));

        assertThat(response.success()).isFalse();
        assertThat(pending.get(SESSION)).contains(action);
        verifyNoInteractions(bookingService);
    }

    @Test
    void shouldRejectWrongActionId() {
        var response = service.confirm(new ConfirmationRequestDTO(
                SESSION, UUID.randomUUID(), true
        ));

        assertThat(response.success()).isFalse();
        assertThat(pending.get(SESSION)).contains(action);
        verifyNoInteractions(bookingService);
    }

    @Test
    void shouldRejectAlreadyConsumedAction() {
        when(bookingService.createBooking(action.bookingRequest()))
                .thenReturn(booking(BookingStatus.CONFIRMED));

        var request = new ConfirmationRequestDTO(SESSION, action.actionId(), true);
        assertThat(service.confirm(request).success()).isTrue();
        assertThat(service.confirm(request).success()).isFalse();
        verify(bookingService, times(1)).createBooking(action.bookingRequest());
    }

    @Test
    void shouldRejectExpiredAction() {
        pending.clear(SESSION);
        var expired = new PendingAction(
                action.actionId(), action.type(), action.bookingRequest(),
                action.flightDetails(), action.cabin(), action.cancellation(),
                Instant.now().minusSeconds(301)
        );
        pending.save(SESSION, expired);

        var response = service.confirm(new ConfirmationRequestDTO(
                SESSION, expired.actionId(), true
        ));

        assertThat(response.success()).isFalse();
        verifyNoInteractions(bookingService);
    }

    @Test
    void shouldReportChangedPriceAndRequireFreshAction() {
        when(bookingService.createBooking(action.bookingRequest()))
                .thenThrow(new ResponseStatusException(HttpStatus.CONFLICT, "The price has changed."));

        var response = service.confirm(new ConfirmationRequestDTO(
                SESSION, action.actionId(), true
        ));

        assertThat(response.success()).isFalse();
        assertThat(response.message()).contains("price has changed");
        assertThat(response.booking()).isNull();
        assertThat(pending.get(SESSION)).isEmpty();
    }

    @Test
    void shouldConfirmCancellationOfExactBooking() {
        var cancelled = booking(BookingStatus.CANCELLED);
        var cancellation = PendingAction.forCancellation(booking(BookingStatus.CONFIRMED));
        pending.save(SESSION, cancellation);
        when(bookingService.cancelBooking(REFERENCE, EMAIL)).thenReturn(cancelled);

        var response = service.confirm(new ConfirmationRequestDTO(
                SESSION, cancellation.actionId(), true
        ));

        assertThat(response.success()).isTrue();
        assertThat(response.booking()).isSameAs(cancelled);
        verify(bookingService).cancelBooking(REFERENCE, EMAIL);
        verifyNoMoreInteractions(bookingService);
    }
}
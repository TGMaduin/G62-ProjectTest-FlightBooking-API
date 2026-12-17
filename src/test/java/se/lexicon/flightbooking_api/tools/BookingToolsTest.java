package se.lexicon.flightbooking_api.tools;

import jakarta.validation.Validation;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.model.ToolContext;
import se.lexicon.flightbooking_api.enums.BookingStatus;
import se.lexicon.flightbooking_api.model.ActionType;
import se.lexicon.flightbooking_api.model.ChatTurnData;
import se.lexicon.flightbooking_api.service.BookingService;
import se.lexicon.flightbooking_api.service.FlightService;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;
import static se.lexicon.flightbooking_api.AssistantTestData.*;

class BookingToolsTest {

    private FlightService flightService;
    private BookingService bookingService;
    private ValidatorFactory validatorFactory;
    private BookingTools tools;
    private ChatTurnData turn;
    private ToolContext context;

    @BeforeEach
    void setUp() {
        flightService = mock(FlightService.class);
        bookingService = mock(BookingService.class);
        validatorFactory = Validation.buildDefaultValidatorFactory();
        tools = new BookingTools(flightService, bookingService, validatorFactory.getValidator());
        turn = new ChatTurnData();
        context = new ToolContext(Map.of(ChatTurnData.CONTEXT_KEY, turn));
    }

    @AfterEach
    void closeValidator() {
        validatorFactory.close();
    }

    @Test
    void shouldPrepareBookingUsingDatabasePriceWithoutExecuting() {
        when(flightService.findById(FLIGHT_ID, 3)).thenReturn(flight(true));

        var result = tools.prepareBooking(
                FLIGHT_ID, CABIN_ID, 3, "Alex Example", EMAIL, context
        );

        assertThat(result.success()).isTrue();
        assertThat(result.data().type()).isEqualTo(ActionType.BOOK_FLIGHT);
        assertThat(result.data().totalPrice()).isEqualByComparingTo(TOTAL);
        assertThat(turn.getPendingAction().bookingRequest()).isEqualTo(request());
        verifyNoInteractions(bookingService);
    }

    @Test
    void shouldRejectCabinFromDifferentFlight() {
        when(flightService.findById(FLIGHT_ID, 3)).thenReturn(flight(true));

        var result = tools.prepareBooking(
                FLIGHT_ID, 999L, 3, "Alex Example", EMAIL, context
        );

        assertThat(result.success()).isFalse();
        assertThat(turn.getPendingAction()).isNull();
        verifyNoInteractions(bookingService);
    }

    @Test
    void shouldRejectUnavailableCabin() {
        when(flightService.findById(FLIGHT_ID, 3)).thenReturn(flight(false));

        var result = tools.prepareBooking(
                FLIGHT_ID, CABIN_ID, 3, "Alex Example", EMAIL, context
        );

        assertThat(result.success()).isFalse();
        assertThat(turn.getPendingAction()).isNull();
    }

    @Test
    void shouldRejectInvalidEmail() {
        when(flightService.findById(FLIGHT_ID, 3)).thenReturn(flight(true));

        var result = tools.prepareBooking(
                FLIGHT_ID, CABIN_ID, 3, "Alex Example", "not-an-email", context
        );

        assertThat(result.success()).isFalse();
        assertThat(turn.getPendingAction()).isNull();
    }

    @Test
    void shouldPrepareCancellationWithoutExecuting() {
        when(bookingService.findByReference(REFERENCE, EMAIL))
                .thenReturn(booking(BookingStatus.CONFIRMED));

        var result = tools.prepareCancellation(REFERENCE, EMAIL, context);

        assertThat(result.success()).isTrue();
        assertThat(result.data().type()).isEqualTo(ActionType.CANCEL_BOOKING);
        assertThat(result.data().bookingReference()).isEqualTo(REFERENCE);
        verify(bookingService).findByReference(REFERENCE, EMAIL);
        verifyNoMoreInteractions(bookingService);
    }

    @Test
    void shouldRejectAlreadyCancelledBooking() {
        when(bookingService.findByReference(REFERENCE, EMAIL))
                .thenReturn(booking(BookingStatus.CANCELLED));

        var result = tools.prepareCancellation(REFERENCE, EMAIL, context);
        assertThat(result.success()).isFalse();
        assertThat(turn.getPendingAction()).isNull();
    }

    @Test
    void shouldDiscardConflictingPreparationsInSameTurn() {
        when(flightService.findById(FLIGHT_ID, 3)).thenReturn(flight(true));

        tools.prepareBooking(FLIGHT_ID, CABIN_ID, 3, "Alex Example", EMAIL, context);
        var second = tools.prepareBooking(FLIGHT_ID, CABIN_ID, 3, "Alex Example", EMAIL, context);

        assertThat(second.success()).isFalse();
        assertThat(turn.getPendingAction()).isNull();
        assertThat(turn.hasConflictingActions()).isTrue();
        verifyNoInteractions(bookingService);
    }
}
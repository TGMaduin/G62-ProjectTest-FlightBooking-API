package se.lexicon.flightbooking_api.tools;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import se.lexicon.flightbooking_api.dto.flight.FlightSearchRequestDTO;
import se.lexicon.flightbooking_api.dto.flight.FlightSearchResponseDTO;
import se.lexicon.flightbooking_api.enums.BookingStatus;
import se.lexicon.flightbooking_api.enums.CabinClass;
import se.lexicon.flightbooking_api.enums.FlightSortOption;
import se.lexicon.flightbooking_api.model.ChatTurnData;
import se.lexicon.flightbooking_api.model.ToolResult;
import se.lexicon.flightbooking_api.service.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static se.lexicon.flightbooking_api.AssistantTestData.*;

class FlightToolsTest {

    private FlightSearchService searchService;
    private FlightService flightService;
    private AirportService airportService;
    private BookingService bookingService;
    private FlightTools tools;
    private ChatTurnData turn;
    private ToolContext context;

    @BeforeEach
    void setUp() {
        searchService = mock(FlightSearchService.class);
        flightService = mock(FlightService.class);
        airportService = mock(AirportService.class);
        bookingService = mock(BookingService.class);
        tools = new FlightTools(searchService, flightService, airportService, bookingService);
        turn = new ChatTurnData();
        context = new ToolContext(Map.of(ChatTurnData.CONTEXT_KEY, turn));
    }

    @Test
    void shouldApplyDefaultSevenDayWindowAndReturnActualSearchData() {
        var search = searchResult();
        when(searchService.search(any())).thenReturn(search);

        var result = search("CPH", "London", null, null, null, null, null);

        var captor = ArgumentCaptor.forClass(FlightSearchRequestDTO.class);
        verify(searchService).search(captor.capture());
        var request = captor.getValue();

        assertThat(request.getDepartureDateFrom()).isEqualTo(LocalDate.now(ZoneOffset.UTC));
        assertThat(request.getDepartureDateTo()).isEqualTo(request.getDepartureDateFrom().plusDays(6));
        assertThat(request.getPassengerCount()).isEqualTo(1);
        assertThat(request.getCabinClass()).isEqualTo(CabinClass.ECONOMY);
        assertThat(request.getSortBy()).isEqualTo(FlightSortOption.PRICE_ASC);
        assertThat(request.getSize()).isEqualTo(10);
        assertThat(result.data()).isSameAs(search);
        assertThat(turn.getFlightSearch()).isSameAs(search);
    }

    @Test
    void shouldUseAnExactDateAndCapPageSize() {
        when(searchService.search(any())).thenReturn(searchResult());

        String date = LocalDate.now(ZoneOffset.UTC).plusDays(10).toString();
        search("CPH", "London", false, date, null, 3, 100);

        var captor = ArgumentCaptor.forClass(FlightSearchRequestDTO.class);
        verify(searchService).search(captor.capture());
        var request = captor.getValue();

        assertThat(request.getDepartureDateFrom()).isEqualTo(LocalDate.parse(date));
        assertThat(request.getDepartureDateTo()).isEqualTo(LocalDate.parse(date));
        assertThat(request.getPassengerCount()).isEqualTo(3);
        assertThat(request.getSize()).isEqualTo(20);
    }

    @Test
    void shouldForwardAdvancedSearchFilters() {
        when(searchService.search(any())).thenReturn(searchResult());

        tools.searchFlights("CPH", "London", false,
                "2027-01-02", "2027-01-07", "12:00", "18:00", null, "21:00",
                3, CabinClass.BUSINESS, null, new BigDecimal("500.00"),
                List.of("SK"), List.of("FR"), "Airbus A320neo", 180,
                FlightSortOption.DURATION_ASC, 1, 5, context);

        var captor = ArgumentCaptor.forClass(FlightSearchRequestDTO.class);
        verify(searchService).search(captor.capture());
        var request = captor.getValue();

        assertThat(request.getCabinClass()).isEqualTo(CabinClass.BUSINESS);
        assertThat(request.getMaxTotalPrice()).isEqualByComparingTo("500.00");
        assertThat(request.getAirlines()).containsExactly("SK");
        assertThat(request.getExcludedAirlines()).containsExactly("FR");
        assertThat(request.getMaxDurationMinutes()).isEqualTo(180);
        assertThat(request.getDepartureTimeFrom().toString()).isEqualTo("12:00");
        assertThat(request.getPage()).isEqualTo(1);
    }

    @Test
    void shouldReturnValidationErrorFromSearchService() {
        when(searchService.search(any())).thenThrow(new ResponseStatusException(
                HttpStatus.BAD_REQUEST, "A destination is required."
        ));

        var result = search("CPH", null, false, null, null, 1, 10);

        assertThat(result.success()).isFalse();
        assertThat(result.message()).contains("destination");
        assertThat(turn.getFlightSearch()).isNull();
    }

    @Test
    void shouldRejectInvalidDateWithoutCallingSearchService() {
        var result = search("CPH", "London", false, "not-a-date", null, 1, 10);
        assertThat(result.success()).isFalse();
        verifyNoInteractions(searchService);
    }

    @Test
    void shouldReturnRealFlightDetails() {
        var flight = flight(true);
        when(flightService.findById(FLIGHT_ID, 3)).thenReturn(flight);

        var result = tools.getFlightDetails(FLIGHT_ID, 3, context);
        assertThat(result.data()).isSameAs(flight);
        assertThat(turn.getFlightDetails()).isSameAs(flight);
    }

    @Test
    void shouldReturnRealBookingLookup() {
        var booking = booking(BookingStatus.CONFIRMED);
        when(bookingService.findByEmail(EMAIL, BookingStatus.CONFIRMED))
                .thenReturn(List.of(booking));

        var result = tools.getMyBookings(EMAIL, BookingStatus.CONFIRMED, context);
        assertThat(result.data()).containsExactly(booking);
        assertThat(turn.getBookings()).containsExactly(booking);
    }

    private ToolResult<FlightSearchResponseDTO> search(
            String departure, String destination, Boolean explore,
            String from, String to, Integer passengers, Integer size
    ) {
        return tools.searchFlights(
                departure, destination, explore, from, to,
                null, null, null, null, passengers, null,
                null, null, null, null, null, null, null, null, size, context
        );
    }
}
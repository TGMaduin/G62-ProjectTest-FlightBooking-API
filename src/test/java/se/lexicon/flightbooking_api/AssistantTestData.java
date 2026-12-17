package se.lexicon.flightbooking_api;

import se.lexicon.flightbooking_api.dto.airport.AirportDTO;
import se.lexicon.flightbooking_api.dto.booking.BookingDTO;
import se.lexicon.flightbooking_api.dto.booking.BookingRequestDTO;
import se.lexicon.flightbooking_api.dto.flight.*;
import se.lexicon.flightbooking_api.enums.BookingStatus;
import se.lexicon.flightbooking_api.enums.CabinClass;
import se.lexicon.flightbooking_api.model.PendingAction;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.List;

public final class AssistantTestData {

    public static final Long FLIGHT_ID = 101L;
    public static final Long CABIN_ID = 201L;
    public static final String EMAIL = "alex@example.com";
    public static final String REFERENCE = "TEST01";
    public static final BigDecimal PRICE = new BigDecimal("45.21");
    public static final BigDecimal TOTAL = new BigDecimal("135.63");

    private static final AirlineDTO AIRLINE =
            new AirlineDTO(1L, "SK", "Scandinavian Airlines", "Sweden");

    private static final AirportDTO DEPARTURE =
            new AirportDTO(2L, "CPH", "Copenhagen Airport",
                    "Copenhagen", "Denmark", "Europe/Copenhagen");

    private static final AirportDTO ARRIVAL =
            new AirportDTO(3L, "LHR", "Heathrow Airport",
                    "London", "United Kingdom", "Europe/London");

    private static final Instant DEPARTURE_TIME =
            Instant.now().plus(10, ChronoUnit.DAYS).truncatedTo(ChronoUnit.SECONDS);
    private static final Instant ARRIVAL_TIME = DEPARTURE_TIME.plusSeconds(7200);
    private static final LocalDateTime DEPARTURE_LOCAL =
            LocalDateTime.ofInstant(DEPARTURE_TIME, ZoneId.of(DEPARTURE.timeZone()));
    private static final LocalDateTime ARRIVAL_LOCAL =
            LocalDateTime.ofInstant(ARRIVAL_TIME, ZoneId.of(ARRIVAL.timeZone()));

    private AssistantTestData() {
    }

    public static CabinDTO cabin(boolean bookable) {
        return new CabinDTO(
                CABIN_ID, CabinClass.ECONOMY, 156, bookable ? 47 : 2,
                PRICE, TOTAL, "EUR", bookable
        );
    }

    public static FlightDetailsDTO flight(boolean bookable) {
        return new FlightDetailsDTO(
                FLIGHT_ID, "SK106", AIRLINE, DEPARTURE, ARRIVAL,
                DEPARTURE_TIME, ARRIVAL_TIME, DEPARTURE_LOCAL, ARRIVAL_LOCAL,
                120, "Airbus A320neo", 3, List.of(cabin(bookable))
        );
    }

    public static FlightSearchResponseDTO searchResult() {
        var item = new FlightSearchResultDTO(
                FLIGHT_ID, CABIN_ID, "SK106", AIRLINE, DEPARTURE, ARRIVAL,
                DEPARTURE_TIME, ARRIVAL_TIME, DEPARTURE_LOCAL, ARRIVAL_LOCAL,
                120, "Airbus A320neo", CabinClass.ECONOMY,
                156, 47, 3, PRICE, TOTAL, "EUR", true
        );
        return new FlightSearchResponseDTO(List.of(item), 0, 10, 1, 1, true, true);
    }

    public static BookingDTO booking(BookingStatus status) {
        return new BookingDTO(
                301L, REFERENCE, "Alex Example", EMAIL,
                FLIGHT_ID, CABIN_ID, "SK106", AIRLINE, DEPARTURE, ARRIVAL,
                DEPARTURE_TIME, ARRIVAL_TIME, DEPARTURE_LOCAL, ARRIVAL_LOCAL,
                120, "Airbus A320neo", CabinClass.ECONOMY, 3,
                PRICE, TOTAL, "EUR", Instant.now(), status,
                status == BookingStatus.CONFIRMED
        );
    }

    public static BookingRequestDTO request() {
        return new BookingRequestDTO(CABIN_ID, 3, "Alex Example", EMAIL, PRICE);
    }

    public static PendingAction action() {
        return PendingAction.forBooking(request(), flight(true), cabin(true));
    }
}
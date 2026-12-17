package se.lexicon.flightbooking_api.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import se.lexicon.flightbooking_api.dto.flight.FlightSearchRequestDTO;
import se.lexicon.flightbooking_api.entity.*;
import se.lexicon.flightbooking_api.enums.*;
import se.lexicon.flightbooking_api.repository.*;

import java.math.BigDecimal;
import java.time.*;

import static org.assertj.core.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class FlightSearchServiceTest {

    @Autowired
    private FlightSearchService flightSearchService;

    @Autowired
    private FlightService flightService;

    @Autowired
    private AirportRepository airportRepository;

    @Autowired
    private AirlineRepository airlineRepository;

    @Autowired
    private FlightRepository flightRepository;

    @Autowired
    private FlightCabinRepository flightCabinRepository;

    @Autowired
    private BookingRepository bookingRepository;

    private LocalDate date;
    private Flight firstFlight;
    private FlightCabin firstCabin;
    private FlightCabin secondCabin;

    @BeforeEach
    void setUp() {

        date = LocalDate.now(ZoneOffset.UTC).plusDays(10);

        Airport cph = airportRepository.save(
                Airport.builder()
                        .iataCode("CPH")
                        .name("Copenhagen Airport")
                        .city("Copenhagen")
                        .country("Denmark")
                        .timeZone("Europe/Copenhagen")
                        .build()
        );

        Airport lhr = airportRepository.save(
                Airport.builder()
                        .iataCode("LHR")
                        .name("London Heathrow Airport")
                        .city("London")
                        .country("United Kingdom")
                        .timeZone("Europe/London")
                        .build()
        );

        Airport lgw = airportRepository.save(
                Airport.builder()
                        .iataCode("LGW")
                        .name("London Gatwick Airport")
                        .city("London")
                        .country("United Kingdom")
                        .timeZone("Europe/London")
                        .build()
        );

        Airline sk = airlineRepository.save(
                Airline.builder()
                        .iataCode("SK")
                        .name("Scandinavian Airlines")
                        .country("Sweden")
                        .build()
        );

        Airline ba = airlineRepository.save(
                Airline.builder()
                        .iataCode("BA")
                        .name("British Airways")
                        .country("United Kingdom")
                        .build()
        );

        firstFlight = createFlight(
                "SK101", sk, cph, lhr, 8
        );

        Flight secondFlight = createFlight(
                "BA201", ba, cph, lgw, 15
        );

        firstCabin = createCabin(
                firstFlight,
                CabinClass.ECONOMY,
                100,
                95,
                "50.00"
        );

        secondCabin = createCabin(
                secondFlight,
                CabinClass.ECONOMY,
                100,
                50,
                "100.00"
        );

        createCabin(
                firstFlight,
                CabinClass.BUSINESS,
                20,
                5,
                "250.00"
        );

        createBooking(
                "TEST01",
                firstCabin,
                3,
                BookingStatus.CONFIRMED
        );

        createBooking(
                "TEST02",
                firstCabin,
                4,
                BookingStatus.CANCELLED
        );
    }

    @Test
    void shouldSearchByCountryAndCity() {

        var result = flightSearchService.search(
                request()
        );

        assertThat(result.totalElements()).isEqualTo(2);

        assertThat(result.content())
                .extracting(r -> r.flightCabinId())
                .containsExactly(
                        firstCabin.getId(),
                        secondCabin.getId()
                );
    }

    @Test
    void shouldOnlyCountConfirmedBookings() {

        var result = flightSearchService.search(
                request()
        );

        assertThat(result.content().getFirst().availableSeats())
                .isEqualTo(2);
    }

    @Test
    void shouldFilterInsufficientCapacityBeforePagination() {

        var request = request();

        request.setPassengerCount(3);
        request.setSize(1);

        var result = flightSearchService.search(request);

        assertThat(result.totalElements()).isEqualTo(1);

        assertThat(result.content().getFirst().flightCabinId())
                .isEqualTo(secondCabin.getId());
    }

    @Test
    void shouldIncludeUnavailableCabinsWhenRequested() {

        var request = request();

        request.setPassengerCount(3);
        request.setIncludeSoldOut(true);

        var result = flightSearchService.search(request);

        assertThat(result.totalElements()).isEqualTo(2);

        assertThat(result.content().getFirst().bookable())
                .isFalse();
    }

    @Test
    void shouldFilterByTotalPrice() {

        var request = request();

        request.setPassengerCount(2);
        request.setMaxTotalPrice(
                new BigDecimal("150.00")
        );

        var result = flightSearchService.search(request);

        assertThat(result.totalElements()).isEqualTo(1);

        assertThat(result.content().getFirst().totalPrice())
                .isEqualByComparingTo("100.00");
    }

    @Test
    void shouldFilterByCabinClass() {

        var request = request();

        request.setCabinClass(CabinClass.BUSINESS);

        var result = flightSearchService.search(request);

        assertThat(result.totalElements()).isEqualTo(1);

        assertThat(result.content().getFirst().cabinClass())
                .isEqualTo(CabinClass.BUSINESS);
    }

    @Test
    void shouldExcludeAirlines() {

        var request = request();

        request.setExcludedAirlines(
                java.util.List.of("SK")
        );

        var result = flightSearchService.search(request);

        assertThat(result.totalElements()).isEqualTo(1);

        assertThat(result.content().getFirst().airline().iataCode())
                .isEqualTo("BA");
    }

    @Test
    void shouldFilterByLocalDepartureTime() {

        var request = request();

        request.setDepartureTimeFrom(LocalTime.of(12, 0));
        request.setDepartureTimeTo(LocalTime.of(18, 0));

        var result = flightSearchService.search(request);

        assertThat(result.totalElements()).isEqualTo(1);

        assertThat(result.content().getFirst().flightCabinId())
                .isEqualTo(secondCabin.getId());
    }

    @Test
    void shouldSortAndPaginate() {

        var request = request();

        request.setSortBy(FlightSortOption.PRICE_DESC);
        request.setSize(1);

        var firstPage = flightSearchService.search(request);

        assertThat(firstPage.totalPages()).isEqualTo(2);

        assertThat(firstPage.content().getFirst().flightCabinId())
                .isEqualTo(secondCabin.getId());

        request.setPage(1);

        var secondPage = flightSearchService.search(request);

        assertThat(secondPage.content().getFirst().flightCabinId())
                .isEqualTo(firstCabin.getId());

        assertThat(secondPage.last()).isTrue();
    }

    @Test
    void shouldRejectMissingDestination() {

        var request = request();

        request.setDestination(null);

        assertThatThrownBy(() ->
                flightSearchService.search(request)
        ).isInstanceOf(ResponseStatusException.class);
    }

    @Test
    void shouldAllowExplorationFromSpecificAirport() {

        var request = request();

        request.setDeparture("CPH");
        request.setDestination(null);
        request.setExploreDestinations(true);

        var result = flightSearchService.search(request);

        assertThat(result.totalElements()).isEqualTo(2);
    }

    @Test
    void shouldRejectExplorationFromCountry() {

        var request = request();

        request.setDeparture("Denmark");
        request.setDestination(null);
        request.setExploreDestinations(true);

        assertThatThrownBy(() ->
                flightSearchService.search(request)
        ).isInstanceOf(ResponseStatusException.class);
    }

    @Test
    void shouldReturnLowestBookableCalendarPrice() {

        var request = request();

        request.setPassengerCount(3);
        request.setDepartureDateTo(date.plusDays(1));

        var result = flightSearchService.calendar(request);

        assertThat(result).hasSize(2);

        assertThat(result.getFirst().lowestPricePerPassenger())
                .isEqualByComparingTo("100.00");

        assertThat(result.getFirst().lowestTotalPrice())
                .isEqualByComparingTo("300.00");

        assertThat(result.getLast().availableFlights())
                .isZero();

        assertThat(result.getLast().lowestPricePerPassenger())
                .isNull();
    }

    @Test
    void shouldReturnAllCabinsForFlight() {

        var details = flightService.findById(
                firstFlight.getId(),
                3
        );

        assertThat(details.cabins()).hasSize(2);

        assertThat(details.cabins().getFirst().availableSeats())
                .isEqualTo(2);

        assertThat(details.cabins().getFirst().bookable())
                .isFalse();

        assertThat(details.cabins().getLast().bookable())
                .isTrue();
    }

    private FlightSearchRequestDTO request() {

        var request = new FlightSearchRequestDTO();

        request.setDeparture("Denmark");
        request.setDestination("London");
        request.setDepartureDateFrom(date);
        request.setDepartureDateTo(date);

        return request;
    }

    private Flight createFlight(
            String number,
            Airline airline,
            Airport departure,
            Airport arrival,
            int hour
    ) {

        Instant departureTime = date
                .atTime(hour, 0)
                .atZone(ZoneId.of(departure.getTimeZone()))
                .toInstant();

        return flightRepository.save(
                Flight.builder()
                        .flightNumber(number)
                        .airline(airline)
                        .departureAirport(departure)
                        .arrivalAirport(arrival)
                        .departureTime(departureTime)
                        .arrivalTime(
                                departureTime.plusSeconds(7200)
                        )
                        .aircraftType("Airbus A320neo")
                        .build()
        );
    }

    private FlightCabin createCabin(
            Flight flight,
            CabinClass cabinClass,
            int capacity,
            int booked,
            String price
    ) {

        return flightCabinRepository.save(
                FlightCabin.builder()
                        .flight(flight)
                        .cabinClass(cabinClass)
                        .capacity(capacity)
                        .initialBookedSeats(booked)
                        .pricePerPassenger(
                                new BigDecimal(price)
                        )
                        .build()
        );
    }

    private void createBooking(
            String reference,
            FlightCabin cabin,
            int passengers,
            BookingStatus status
    ) {

        bookingRepository.save(
                Booking.builder()
                        .bookingReference(reference)
                        .flightCabin(cabin)
                        .contactName("Alex Example")
                        .contactEmail("alex@example.com")
                        .passengerCount(passengers)
                        .bookedPricePerPassenger(
                                cabin.getPricePerPassenger()
                        )
                        .bookingTime(Instant.now())
                        .status(status)
                        .build()
        );
    }
}
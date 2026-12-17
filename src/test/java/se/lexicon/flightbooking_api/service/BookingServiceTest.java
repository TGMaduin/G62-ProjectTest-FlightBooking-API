package se.lexicon.flightbooking_api.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import se.lexicon.flightbooking_api.dto.booking.BookingRequestDTO;
import se.lexicon.flightbooking_api.entity.*;
import se.lexicon.flightbooking_api.enums.*;
import se.lexicon.flightbooking_api.repository.*;
import org.assertj.core.api.ThrowableAssert;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

import static org.assertj.core.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class BookingServiceTest {

    @Autowired private BookingService bookingService;
    @Autowired private FlightService flightService;
    @Autowired private AirportRepository airportRepository;
    @Autowired private AirlineRepository airlineRepository;
    @Autowired private FlightRepository flightRepository;
    @Autowired private FlightCabinRepository flightCabinRepository;
    @Autowired private BookingRepository bookingRepository;

    private Flight flight;
    private FlightCabin cabin;
    private Airline airline;
    private Airport departureAirport;
    private Airport arrivalAirport;

    private static final String EMAIL = "alex@example.com";
    private static final BigDecimal PRICE = new BigDecimal("100.00");

    @BeforeEach
    void setUp() {
        departureAirport = airportRepository.save(Airport.builder()
                .iataCode("CPH")
                .name("Copenhagen Airport")
                .city("Copenhagen")
                .country("Denmark")
                .timeZone("Europe/Copenhagen")
                .build());

        arrivalAirport = airportRepository.save(Airport.builder()
                .iataCode("LHR")
                .name("London Heathrow Airport")
                .city("London")
                .country("United Kingdom")
                .timeZone("Europe/London")
                .build());

        airline = airlineRepository.save(Airline.builder()
                .iataCode("SK")
                .name("Scandinavian Airlines")
                .country("Sweden")
                .build());

        flight = createFlight("SK501", Instant.now().plus(10, ChronoUnit.DAYS));
        cabin = createCabin(flight);
    }

    @Test
    void shouldCreateBookingForMultiplePassengers() {
        var booking = bookingService.createBooking(request(3, PRICE));

        assertThat(booking.bookingReference()).matches("[A-HJ-NP-Z2-9]{6}");
        assertThat(booking.passengerCount()).isEqualTo(3);
        assertThat(booking.status()).isEqualTo(BookingStatus.CONFIRMED);
        assertThat(booking.totalPrice()).isEqualByComparingTo("300.00");
        assertThat(booking.flightCabinId()).isEqualTo(cabin.getId());
        assertThat(booking.cancellable()).isTrue();
    }

    @Test
    void shouldReduceAvailableSeatsAfterBooking() {
        bookingService.createBooking(request(3, PRICE));
        assertThat(availableSeats()).isEqualTo(2);
    }

    @Test
    void shouldRejectBookingWithoutEnoughSeats() {
        bookingService.createBooking(request(3, PRICE));

        assertStatus(HttpStatus.CONFLICT, () ->
                bookingService.createBooking(request(3, PRICE))
        );

        assertThat(availableSeats()).isEqualTo(2);
    }

    @Test
    void shouldAllowBookingAllRemainingSeats() {
        bookingService.createBooking(request(5, PRICE));
        assertThat(availableSeats()).isZero();
    }

    @Test
    void shouldRejectChangedPrice() {
        assertStatus(HttpStatus.CONFLICT, () ->
                bookingService.createBooking(request(2, new BigDecimal("90.00")))
        );
        assertThat(availableSeats()).isEqualTo(5);
    }

    @Test
    void shouldPreserveOriginalBookingPrice() {
        var booking = bookingService.createBooking(request(2, PRICE));

        cabin.setPricePerPassenger(new BigDecimal("150.00"));
        flightCabinRepository.saveAndFlush(cabin);

        var savedBooking = bookingService.findByReference(
                booking.bookingReference(), EMAIL
        );

        assertThat(savedBooking.pricePerPassenger()).isEqualByComparingTo("100.00");
        assertThat(savedBooking.totalPrice()).isEqualByComparingTo("200.00");
    }

    @Test
    void shouldFindBookingsByEmailAndStatus() {
        var firstBooking = bookingService.createBooking(request(1, PRICE));
        bookingService.createBooking(request(2, PRICE));
        bookingService.cancelBooking(firstBooking.bookingReference(), EMAIL);

        assertThat(bookingService.findByEmail(EMAIL, null)).hasSize(2);
        assertThat(bookingService.findByEmail(EMAIL, BookingStatus.CONFIRMED))
                .hasSize(1);
        assertThat(bookingService.findByEmail(EMAIL, BookingStatus.CANCELLED))
                .hasSize(1);
    }

    @Test
    void shouldFindBookingIgnoringEmailAndReferenceCase() {
        var booking = bookingService.createBooking(request(1, PRICE));

        var result = bookingService.findByReference(
                booking.bookingReference().toLowerCase(java.util.Locale.ROOT),
                "ALEX@EXAMPLE.COM"
        );

        assertThat(result.bookingReference()).isEqualTo(booking.bookingReference());
    }

    @Test
    void shouldRejectCancellationWithIncorrectEmail() {
        var booking = bookingService.createBooking(request(2, PRICE));

        assertStatus(HttpStatus.NOT_FOUND, () ->
                bookingService.cancelBooking(
                        booking.bookingReference(), "another@example.com"
                )
        );
        assertThat(availableSeats()).isEqualTo(3);
    }

    @Test
    void shouldCancelBookingAndReleaseSeats() {
        var booking = bookingService.createBooking(request(3, PRICE));
        assertThat(availableSeats()).isEqualTo(2);

        var cancelled = bookingService.cancelBooking(booking.bookingReference(), EMAIL);

        assertThat(cancelled.status()).isEqualTo(BookingStatus.CANCELLED);
        assertThat(cancelled.cancellable()).isFalse();
        assertThat(availableSeats()).isEqualTo(5);
        assertThat(bookingRepository.findByBookingReferenceIgnoreCase(
                booking.bookingReference()
        )).isPresent();
    }

    @Test
    void shouldNotReleaseSeatsTwice() {
        var booking = bookingService.createBooking(request(3, PRICE));

        bookingService.cancelBooking(booking.bookingReference(), EMAIL);
        bookingService.cancelBooking(booking.bookingReference(), EMAIL);

        assertThat(availableSeats()).isEqualTo(5);
    }

    @Test
    void shouldRejectBookingForDepartedFlight() {
        Flight departed = createFlight("SK502", Instant.now().minus(1, ChronoUnit.DAYS));
        FlightCabin departedCabin = createCabin(departed);

        var request = new BookingRequestDTO(
                departedCabin.getId(), 1, "Alex Example", EMAIL, PRICE
        );

        assertStatus(HttpStatus.CONFLICT, () -> bookingService.createBooking(request));
    }

    @Test
    void shouldRejectCancellationForDepartedFlight() {
        Flight departed = createFlight("SK503", Instant.now().minus(1, ChronoUnit.DAYS));
        FlightCabin departedCabin = createCabin(departed);

        bookingRepository.saveAndFlush(Booking.builder()
                .bookingReference("TEST01")
                .flightCabin(departedCabin)
                .contactName("Alex Example")
                .contactEmail(EMAIL)
                .passengerCount(1)
                .bookedPricePerPassenger(PRICE)
                .bookingTime(Instant.now().minus(2, ChronoUnit.DAYS))
                .status(BookingStatus.CONFIRMED)
                .build());

        assertStatus(HttpStatus.CONFLICT, () ->
                bookingService.cancelBooking("TEST01", EMAIL)
        );
    }

    @Test
    void shouldRejectInvalidBookingRequest() {
        assertStatus(HttpStatus.BAD_REQUEST, () ->
                bookingService.createBooking(request(0, PRICE))
        );
    }

    private void assertStatus(
            HttpStatus expected,
            ThrowableAssert.ThrowingCallable operation
    ) {
        assertThatThrownBy(operation).isInstanceOfSatisfying(
                ResponseStatusException.class,
                exception -> assertThat(exception.getStatusCode()).isEqualTo(expected)
        );
    }

    private BookingRequestDTO request(int passengers, BigDecimal price) {
        return new BookingRequestDTO(cabin.getId(), passengers, "Alex Example", EMAIL, price);
    }

    private int availableSeats() {
        return flightService.findById(flight.getId(), 1)
                .cabins().getFirst().availableSeats();
    }

    private Flight createFlight(String flightNumber, Instant departureTime) {
        return flightRepository.save(Flight.builder()
                .flightNumber(flightNumber)
                .airline(airline)
                .departureAirport(departureAirport)
                .arrivalAirport(arrivalAirport)
                .departureTime(departureTime)
                .arrivalTime(departureTime.plusSeconds(7200))
                .aircraftType("Airbus A320neo")
                .build());
    }

    private FlightCabin createCabin(Flight flight) {
        return flightCabinRepository.save(FlightCabin.builder()
                .flight(flight)
                .cabinClass(CabinClass.ECONOMY)
                .capacity(100)
                .initialBookedSeats(95)
                .pricePerPassenger(PRICE)
                .build());
    }
}
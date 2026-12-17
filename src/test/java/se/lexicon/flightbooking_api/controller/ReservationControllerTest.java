package se.lexicon.flightbooking_api.controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;
import se.lexicon.flightbooking_api.entity.Airline;
import se.lexicon.flightbooking_api.entity.Airport;
import se.lexicon.flightbooking_api.entity.Booking;
import se.lexicon.flightbooking_api.entity.Flight;
import se.lexicon.flightbooking_api.entity.FlightCabin;
import se.lexicon.flightbooking_api.enums.BookingStatus;
import se.lexicon.flightbooking_api.enums.CabinClass;
import se.lexicon.flightbooking_api.repository.AirlineRepository;
import se.lexicon.flightbooking_api.repository.AirportRepository;
import se.lexicon.flightbooking_api.repository.BookingRepository;
import se.lexicon.flightbooking_api.repository.FlightCabinRepository;
import se.lexicon.flightbooking_api.repository.FlightRepository;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class ReservationControllerTest {

    private static final String EMAIL = "reservation-controller@example.com";

    @Autowired private MockMvc mockMvc;
    @Autowired private AirportRepository airportRepository;
    @Autowired private AirlineRepository airlineRepository;
    @Autowired private FlightRepository flightRepository;
    @Autowired private FlightCabinRepository flightCabinRepository;
    @Autowired private BookingRepository bookingRepository;

    private LocalDate departureDate;
    private FlightCabin availableCabin;
    private FlightCabin soldOutCabin;

    @BeforeEach
    void setUp() {
        departureDate = LocalDate.now(ZoneOffset.UTC).plusDays(10);

        Airport departure = airportRepository.save(Airport.builder()
                .iataCode("TAA").name("Test Departure Airport")
                .city("Test Departure").country("Testland").timeZone("UTC").build());
        Airport arrival = airportRepository.save(Airport.builder()
                .iataCode("TBB").name("Test Arrival Airport")
                .city("Test Arrival").country("Otherland").timeZone("UTC").build());
        Airline airline = airlineRepository.save(Airline.builder()
                .iataCode("TS").name("Test Airlines").country("Testland").build());

        Instant time = departureDate.atTime(10, 0).toInstant(ZoneOffset.UTC);
        Flight available = createFlight("TS001", airline, departure, arrival, time);
        Flight soldOut = createFlight("TS002", airline, departure, arrival, time.plusSeconds(3600));

        availableCabin = createCabin(available, 2, "100.00");
        soldOutCabin = createCabin(soldOut, 10, "80.00");
    }

    @Test
    void searchReturnsAvailableCabinsAndCanIncludeSoldOut() throws Exception {
        mockMvc.perform(search("/api/flights/search"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].flightNumber").value("TS001"))
                .andExpect(jsonPath("$.content[0].availableSeats").value(8))
                .andExpect(jsonPath("$.content[0].totalPrice").value(300.0));

        mockMvc.perform(search("/api/flights/search").param("includeSoldOut", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.content[0].bookable").value(false));

        mockMvc.perform(search("/api/flights/calendar"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].date").value(departureDate.toString()))
                .andExpect(jsonPath("$[0].availableFlights").value(1))
                .andExpect(jsonPath("$[0].lowestPricePerPassenger").value(100.0));
    }

    @Test
    void bookingAndCancellationUpdateSeatAvailabilityAndKeepHistory() throws Exception {
        mockMvc.perform(post("/api/bookings")
                        .contentType("application/json")
                        .content(bookingRequest(availableCabin, 3, "100.00", EMAIL)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.bookingReference").isNotEmpty())
                .andExpect(jsonPath("$.passengerCount").value(3))
                .andExpect(jsonPath("$.totalPrice").value(300.0))
                .andExpect(jsonPath("$.status").value("CONFIRMED"));

        Booking booking = bookingRepository
                .findByContactEmailIgnoreCaseOrderByBookingTimeDesc(EMAIL)
                .getFirst();
        String reference = booking.getBookingReference();

        mockMvc.perform(get("/api/bookings").param("email", EMAIL)
                        .param("status", "CONFIRMED"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].bookingReference").value(reference));

        mockMvc.perform(get("/api/bookings/{reference}", reference).param("email", EMAIL))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CONFIRMED"));

        mockMvc.perform(get("/api/flights/{id}", availableCabin.getFlight().getId())
                        .param("passengerCount", "3"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cabins[0].availableSeats").value(5));

        mockMvc.perform(patch("/api/bookings/{reference}/cancel", reference)
                        .contentType("application/json")
                        .content("{\"email\":\"" + EMAIL + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"))
                .andExpect(jsonPath("$.cancellable").value(false));

        mockMvc.perform(get("/api/flights/{id}", availableCabin.getFlight().getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cabins[0].availableSeats").value(8));

        mockMvc.perform(get("/api/bookings").param("email", EMAIL)
                        .param("status", "CANCELLED"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].bookingReference").value(reference));

        assertThat(bookingRepository.sumPassengerCountByStatus(
                availableCabin.getId(), BookingStatus.CONFIRMED)).isZero();
    }

    @Test
    void rejectsBookingWhenNoSeatsAreAvailable() throws Exception {
        mockMvc.perform(post("/api/bookings")
                        .contentType("application/json")
                        .content(bookingRequest(soldOutCabin, 1, "80.00", EMAIL)))
                .andExpect(status().isConflict());

        assertThat(bookingRepository.findByContactEmailIgnoreCaseOrderByBookingTimeDesc(EMAIL))
                .isEmpty();
    }

    @Test
    void rejectsOutdatedBookingPrice() throws Exception {
        mockMvc.perform(post("/api/bookings")
                        .contentType("application/json")
                        .content(bookingRequest(availableCabin, 1, "50.00", EMAIL)))
                .andExpect(status().isConflict());
    }

    @Test
    void rejectsInvalidBookingContact() throws Exception {
        mockMvc.perform(post("/api/bookings")
                        .contentType("application/json")
                        .content(bookingRequest(availableCabin, 1, "100.00", "not-an-email")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void rejectsCancellationWithDifferentEmail() throws Exception {
        Booking booking = bookingRepository.saveAndFlush(Booking.builder()
                .bookingReference("TEST07")
                .flightCabin(availableCabin)
                .contactName("Test Person")
                .contactEmail(EMAIL)
                .passengerCount(1)
                .bookedPricePerPassenger(availableCabin.getPricePerPassenger())
                .bookingTime(Instant.now())
                .status(BookingStatus.CONFIRMED)
                .build());

        mockMvc.perform(patch("/api/bookings/{reference}/cancel", booking.getBookingReference())
                        .contentType("application/json")
                        .content("{\"email\":\"different@example.com\"}"))
                .andExpect(status().isNotFound());

        assertThat(bookingRepository.findById(booking.getId()).orElseThrow().getStatus())
                .isEqualTo(BookingStatus.CONFIRMED);
    }

    @Test
    void rejectsMissingDestinationUnlessExplorationWasRequested() throws Exception {
        mockMvc.perform(get("/api/flights/search")
                        .param("departure", "TAA")
                        .param("departureDateFrom", departureDate.toString()))
                .andExpect(status().isBadRequest());
    }

    @Test
    void canExploreFromSpecificDepartureAirport() throws Exception {
        mockMvc.perform(get("/api/flights/search")
                        .param("departure", "TAA")
                        .param("exploreDestinations", "true")
                        .param("departureDateFrom", departureDate.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].departureAirport.iataCode").value("TAA"));
    }

    @Test
    void chatRejectsBlankInputBeforeCallingTheModel() throws Exception {
        mockMvc.perform(post("/api/chat")
                        .contentType("application/json")
                        .content("{\"sessionId\":\"controller-test\",\"message\":\"\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void confirmationRejectsUnknownPendingActionWithoutCreatingBooking() throws Exception {
        mockMvc.perform(post("/api/chat/confirm")
                        .contentType("application/json")
                        .content("""
                                {
                                  "sessionId": "controller-test",
                                  "actionId": "%s",
                                  "confirmed": true
                                }
                                """.formatted(UUID.randomUUID())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(false));

        assertThat(bookingRepository.findByContactEmailIgnoreCaseOrderByBookingTimeDesc(EMAIL))
                .isEmpty();
    }

    private MockHttpServletRequestBuilder search(String path) {
        return get(path)
                .param("departure", "TAA")
                .param("destination", "TBB")
                .param("departureDateFrom", departureDate.toString())
                .param("departureDateTo", departureDate.toString())
                .param("passengerCount", "3");
    }

    private Flight createFlight(String number, Airline airline, Airport departure,
                                Airport arrival, Instant time) {
        return flightRepository.save(Flight.builder()
                .flightNumber(number)
                .airline(airline)
                .departureAirport(departure)
                .arrivalAirport(arrival)
                .departureTime(time)
                .arrivalTime(time.plusSeconds(7200))
                .aircraftType("Airbus A320")
                .build());
    }

    private FlightCabin createCabin(Flight flight, int initiallyBooked, String price) {
        return flightCabinRepository.saveAndFlush(FlightCabin.builder()
                .flight(flight)
                .cabinClass(CabinClass.ECONOMY)
                .capacity(10)
                .initialBookedSeats(initiallyBooked)
                .pricePerPassenger(new BigDecimal(price))
                .build());
    }

    private String bookingRequest(FlightCabin cabin, int count, String price, String email) {
        return """
                {
                  "flightCabinId": %d,
                  "passengerCount": %d,
                  "contactName": "Test Person",
                  "contactEmail": "%s",
                  "expectedPricePerPassenger": %s
                }
                """.formatted(cabin.getId(), count, email, price);
    }
}
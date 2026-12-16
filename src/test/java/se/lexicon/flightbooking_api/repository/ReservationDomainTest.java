package se.lexicon.flightbooking_api.repository;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import se.lexicon.flightbooking_api.entity.*;
import se.lexicon.flightbooking_api.enums.BookingStatus;
import se.lexicon.flightbooking_api.enums.CabinClass;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class ReservationDomainTest {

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

    @PersistenceContext
    private EntityManager entityManager;

    @Test
    void shouldPersistReservationDomain() {

        // Airports

        Airport copenhagen = airportRepository.save(
                Airport.builder()
                        .iataCode("CPH")
                        .name("Copenhagen Airport")
                        .city("Copenhagen")
                        .country("Denmark")
                        .timeZone("Europe/Copenhagen")
                        .build()
        );

        Airport london = airportRepository.save(
                Airport.builder()
                        .iataCode("LHR")
                        .name("London Heathrow Airport")
                        .city("London")
                        .country("United Kingdom")
                        .timeZone("Europe/London")
                        .build()
        );

        // Airline

        Airline airline = airlineRepository.save(
                Airline.builder()
                        .iataCode("SK")
                        .name("Scandinavian Airlines")
                        .country("Sweden")
                        .build()
        );

        // Flight

        Flight flight = flightRepository.save(
                Flight.builder()
                        .flightNumber("SK501")
                        .airline(airline)
                        .departureAirport(copenhagen)
                        .arrivalAirport(london)
                        .departureTime(
                                Instant.parse("2027-01-10T09:00:00Z")
                        )
                        .arrivalTime(
                                Instant.parse("2027-01-10T11:00:00Z")
                        )
                        .aircraftType("Airbus A320neo")
                        .build()
        );

        // Cabin

        FlightCabin cabin = flightCabinRepository.save(
                FlightCabin.builder()
                        .flight(flight)
                        .cabinClass(CabinClass.ECONOMY)
                        .capacity(150)
                        .initialBookedSeats(100)
                        .pricePerPassenger(new BigDecimal("149.00"))
                        .build()
        );

        // Booking

        Booking booking = bookingRepository.save(
                Booking.builder()
                        .flightCabin(cabin)
                        .bookingReference("TEST01")
                        .contactName("Alex Example")
                        .contactEmail("alex@example.com")
                        .passengerCount(2)
                        .bookedPricePerPassenger(
                                cabin.getPricePerPassenger()
                        )
                        .bookingTime(Instant.now())
                        .build()
        );

        // Force database writes and clear cached entities

        entityManager.flush();
        entityManager.clear();

        // Reload from database

        Booking savedBooking = bookingRepository
                .findById(booking.getId())
                .orElseThrow();

        FlightCabin savedCabin = savedBooking.getFlightCabin();
        Flight savedFlight = savedCabin.getFlight();

        // Verify relationships

        assertThat(savedFlight.getAirline().getIataCode())
                .isEqualTo("SK");

        assertThat(savedFlight.getDepartureAirport().getIataCode())
                .isEqualTo("CPH");

        assertThat(savedFlight.getArrivalAirport().getIataCode())
                .isEqualTo("LHR");

        // Verify flight times

        assertThat(savedFlight.getDepartureLocalTime())
                .isEqualTo(
                        LocalDateTime.of(2027, 1, 10, 10, 0)
                );

        assertThat(savedFlight.getArrivalLocalTime())
                .isEqualTo(
                        LocalDateTime.of(2027, 1, 10, 11, 0)
                );

        assertThat(savedFlight.getDurationMinutes())
                .isEqualTo(120);

        // Verify booking information

        assertThat(savedBooking.getStatus())
                .isEqualTo(BookingStatus.CONFIRMED);

        assertThat(savedBooking.getTotalPrice())
                .isEqualByComparingTo("298.00");

        // Verify booked and available seats

        long bookedSeats =
                bookingRepository.sumPassengerCountByStatus(
                        savedCabin.getId(),
                        BookingStatus.CONFIRMED
                );

        long availableSeats =
                savedCabin.getCapacity()
                        - savedCabin.getInitialBookedSeats()
                        - bookedSeats;

        assertThat(bookedSeats).isEqualTo(2);
        assertThat(availableSeats).isEqualTo(48);

        // Verify cancelled bookings are excluded

        savedBooking.setStatus(BookingStatus.CANCELLED);
        bookingRepository.saveAndFlush(savedBooking);

        long remainingBookedSeats =
                bookingRepository.sumPassengerCountByStatus(
                        savedCabin.getId(),
                        BookingStatus.CONFIRMED
                );

        assertThat(remainingBookedSeats).isZero();

        assertThat(
                bookingRepository.findById(savedBooking.getId())
        ).isPresent();
    }
}
package se.lexicon.flightbooking_api.dto.booking;

import se.lexicon.flightbooking_api.dto.airport.AirportDTO;
import se.lexicon.flightbooking_api.dto.flight.AirlineDTO;
import se.lexicon.flightbooking_api.entity.Booking;
import se.lexicon.flightbooking_api.entity.Flight;
import se.lexicon.flightbooking_api.entity.FlightCabin;
import se.lexicon.flightbooking_api.enums.BookingStatus;
import se.lexicon.flightbooking_api.enums.CabinClass;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;

public record BookingDTO(
        Long bookingId,
        String bookingReference,
        String contactName,
        String contactEmail,
        Long flightId,
        Long flightCabinId,
        String flightNumber,
        AirlineDTO airline,
        AirportDTO departureAirport,
        AirportDTO arrivalAirport,
        Instant departureTime,
        Instant arrivalTime,
        LocalDateTime departureLocalTime,
        LocalDateTime arrivalLocalTime,
        int durationMinutes,
        String aircraftType,
        CabinClass cabinClass,
        int passengerCount,
        BigDecimal pricePerPassenger,
        BigDecimal totalPrice,
        String currency,
        Instant bookingTime,
        BookingStatus status,
        boolean cancellable
) {
    public static BookingDTO from(Booking booking) {
        FlightCabin cabin = booking.getFlightCabin();
        Flight flight = cabin.getFlight();

        return new BookingDTO(
                booking.getId(),
                booking.getBookingReference(),
                booking.getContactName(),
                booking.getContactEmail(),
                flight.getId(),
                cabin.getId(),
                flight.getFlightNumber(),
                AirlineDTO.from(flight.getAirline()),
                AirportDTO.from(flight.getDepartureAirport()),
                AirportDTO.from(flight.getArrivalAirport()),
                flight.getDepartureTime(),
                flight.getArrivalTime(),
                flight.getDepartureLocalTime(),
                flight.getArrivalLocalTime(),
                flight.getDurationMinutes(),
                flight.getAircraftType(),
                cabin.getCabinClass(),
                booking.getPassengerCount(),
                booking.getBookedPricePerPassenger(),
                booking.getTotalPrice(),
                "EUR",
                booking.getBookingTime(),
                booking.getStatus(),
                booking.getStatus() == BookingStatus.CONFIRMED
                        && flight.getDepartureTime().isAfter(Instant.now())
        );
    }
}
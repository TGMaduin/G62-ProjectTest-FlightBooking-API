package se.lexicon.flightbooking_api.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;

@Entity
@Table(
        name = "flights",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_flight_departure",
                        columnNames = {
                                "airline_id",
                                "flight_number",
                                "departure_time"
                        }
                )
        },
        indexes = {
                @Index(
                        name = "idx_flight_departure",
                        columnList = "departure_airport_id, departure_local_time"
                ),
                @Index(
                        name = "idx_flight_arrival",
                        columnList = "arrival_airport_id, arrival_local_time"
                ),
                @Index(
                        name = "idx_flight_departure_time",
                        columnList = "departure_time"
                )
        },
        check = @CheckConstraint(
                name = "chk_flight_times",
                constraint = "arrival_time > departure_time AND duration_minutes > 0"
        )
)
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Flight {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "flight_number", nullable = false,
            length = 10)
    private String flightNumber;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "airline_id", nullable = false)
    private Airline airline;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "departure_airport_id", nullable = false)
    private Airport departureAirport;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "arrival_airport_id", nullable = false)
    private Airport arrivalAirport;

    @Column(name = "departure_time", nullable = false)
    private Instant departureTime;

    @Column(name = "arrival_time", nullable = false)
    private Instant arrivalTime;

    @Column(name = "departure_local_time", nullable = false)
    private LocalDateTime departureLocalTime;

    @Column(name = "arrival_local_time", nullable = false)
    private LocalDateTime arrivalLocalTime;

    @Column(name = "duration_minutes", nullable = false)
    private int durationMinutes;

    @Column(name = "aircraft_type", nullable = false,
            length = 100)
    private String aircraftType;

    @Builder
    public Flight(
            String flightNumber,
            Airline airline,
            Airport departureAirport,
            Airport arrivalAirport,
            Instant departureTime,
            Instant arrivalTime,
            String aircraftType
    ) {
        if (departureAirport.getIataCode()
                .equalsIgnoreCase(arrivalAirport.getIataCode())) {
            throw new IllegalArgumentException(
                    "Departure and arrival airports must be different"
            );
        }

        if (!arrivalTime.isAfter(departureTime)) {
            throw new IllegalArgumentException(
                    "Arrival time must be after departure time"
            );
        }

        this.flightNumber = flightNumber;
        this.airline = airline;
        this.departureAirport = departureAirport;
        this.arrivalAirport = arrivalAirport;
        this.departureTime = departureTime;
        this.arrivalTime = arrivalTime;
        this.aircraftType = aircraftType;

        this.departureLocalTime = LocalDateTime.ofInstant(
                departureTime,
                ZoneId.of(departureAirport.getTimeZone())
        );

        this.arrivalLocalTime = LocalDateTime.ofInstant(
                arrivalTime,
                ZoneId.of(arrivalAirport.getTimeZone())
        );

        this.durationMinutes = Math.toIntExact(
                Duration.between(departureTime, arrivalTime)
                        .toMinutes()
        );

        if (durationMinutes <= 0) {
            throw new IllegalArgumentException(
                    "Flight duration must be at least one minute"
            );
        }
    }
}
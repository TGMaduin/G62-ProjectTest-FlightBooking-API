package se.lexicon.flightbooking_api.entity;

import jakarta.persistence.*;
import lombok.*;
import se.lexicon.flightbooking_api.enums.BookingStatus;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(
        name = "bookings",
        indexes = {
                @Index(
                        name = "idx_booking_email",
                        columnList = "contact_email"
                ),
                @Index(
                        name = "idx_booking_cabin_status",
                        columnList = "flight_cabin_id, status"
                )
        },
        check = {
                @CheckConstraint(
                        name = "chk_booking_passenger_count",
                        constraint = "passenger_count > 0"
                ),
                @CheckConstraint(
                        name = "chk_booking_price",
                        constraint = "booked_price_per_passenger > 0"
                )
        }
)
@Getter
@Setter
@Builder
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class Booking {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "flight_cabin_id", nullable = false)
    private FlightCabin flightCabin;

    @Column(name = "booking_reference", nullable = false,
            unique = true, length = 6)
    private String bookingReference;

    @Column(name = "contact_name", nullable = false,
            length = 150)
    private String contactName;

    @Column(name = "contact_email", nullable = false,
            length = 254)
    private String contactEmail;

    @Column(name = "passenger_count", nullable = false)
    private int passengerCount;

    @Column(name = "booked_price_per_passenger",
            nullable = false, precision = 10, scale = 2)
    private BigDecimal bookedPricePerPassenger;

    @Column(name = "booking_time", nullable = false)
    private Instant bookingTime;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private BookingStatus status = BookingStatus.CONFIRMED;

    public BigDecimal getTotalPrice() {
        return bookedPricePerPassenger.multiply(
                BigDecimal.valueOf(passengerCount)
        );
    }
}
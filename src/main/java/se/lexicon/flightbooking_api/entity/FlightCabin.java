package se.lexicon.flightbooking_api.entity;

import jakarta.persistence.*;
import lombok.*;
import se.lexicon.flightbooking_api.enums.CabinClass;

import java.math.BigDecimal;

@Entity
@Table(
        name = "flight_cabins",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_flight_cabin_class",
                        columnNames = {
                                "flight_id",
                                "cabin_class"
                        }
                )
        },
        check = {
                @CheckConstraint(
                        name = "chk_cabin_capacity",
                        constraint = "capacity > 0"
                ),
                @CheckConstraint(
                        name = "chk_cabin_initial_booked",
                        constraint = "initial_booked_seats >= 0 AND initial_booked_seats <= capacity"
                ),
                @CheckConstraint(
                        name = "chk_cabin_price",
                        constraint = "price_per_passenger > 0"
                )
        }
)
@Getter
@Setter
@Builder
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class FlightCabin {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "flight_id", nullable = false)
    private Flight flight;

    @Enumerated(EnumType.STRING)
    @Column(name = "cabin_class", nullable = false,
            length = 20)
    private CabinClass cabinClass;

    @Column(nullable = false)
    private int capacity;

    @Column(name = "initial_booked_seats", nullable = false)
    private int initialBookedSeats;

    @Column(name = "price_per_passenger", nullable = false,
            precision = 10, scale = 2)
    private BigDecimal pricePerPassenger;
}
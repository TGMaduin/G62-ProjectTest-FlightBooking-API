package se.lexicon.flightbooking_api.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(
        name = "airports",
        indexes = {
                @Index(name = "idx_airport_city",
                        columnList = "city"),
                @Index(name = "idx_airport_country",
                        columnList = "country")
        }
)
@Getter
@Setter
@Builder
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class Airport {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "iata_code", nullable = false,
            unique = true, length = 3)
    private String iataCode;

    @Column(nullable = false, length = 150)
    private String name;

    @Column(nullable = false, length = 100)
    private String city;

    @Column(nullable = false, length = 100)
    private String country;

    @Column(name = "time_zone", nullable = false,
            length = 100)
    private String timeZone;
}
package se.lexicon.flightbooking_api.dto.flight;

import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;
import org.springframework.format.annotation.DateTimeFormat;
import se.lexicon.flightbooking_api.enums.CabinClass;
import se.lexicon.flightbooking_api.enums.FlightSortOption;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
public class FlightSearchRequestDTO {

    @NotBlank
    @Size(max = 150)
    private String departure;

    @Size(max = 150)
    private String destination;

    private boolean exploreDestinations = false;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate departureDateFrom;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate departureDateTo;

    @DateTimeFormat(iso = DateTimeFormat.ISO.TIME)
    private LocalTime departureTimeFrom;

    @DateTimeFormat(iso = DateTimeFormat.ISO.TIME)
    private LocalTime departureTimeTo;

    @DateTimeFormat(iso = DateTimeFormat.ISO.TIME)
    private LocalTime arrivalTimeFrom;

    @DateTimeFormat(iso = DateTimeFormat.ISO.TIME)
    private LocalTime arrivalTimeTo;

    @Min(1)
    @Max(50)
    private int passengerCount = 1;

    @NotNull
    private CabinClass cabinClass = CabinClass.ECONOMY;

    @DecimalMin("0.01")
    private BigDecimal maxPricePerPassenger;

    @DecimalMin("0.01")
    private BigDecimal maxTotalPrice;

    @Size(max = 30)
    private List<String> airlines = new ArrayList<>();

    @Size(max = 30)
    private List<String> excludedAirlines = new ArrayList<>();

    @Size(max = 100)
    private String aircraftType;

    @Positive
    private Integer maxDurationMinutes;

    private boolean includeSoldOut = false;

    @NotNull
    private FlightSortOption sortBy = FlightSortOption.PRICE_ASC;

    @Min(0)
    private int page = 0;

    @Min(1)
    @Max(100)
    private int size = 20;
}
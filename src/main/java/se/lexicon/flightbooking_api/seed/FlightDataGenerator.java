package se.lexicon.flightbooking_api.seed;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import se.lexicon.flightbooking_api.entity.*;
import se.lexicon.flightbooking_api.enums.BookingStatus;
import se.lexicon.flightbooking_api.enums.CabinClass;
import se.lexicon.flightbooking_api.repository.*;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.*;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class FlightDataGenerator {

    private static final int DAYS = 90;
    private static final long RANDOM_SEED = 62026L;

    private final AirportRepository airportRepository;
    private final AirlineRepository airlineRepository;
    private final FlightRepository flightRepository;
    private final FlightCabinRepository flightCabinRepository;
    private final BookingRepository bookingRepository;

    public void generate() {

        Random random = new Random(RANDOM_SEED);
        Instant now = Instant.now();

        Map<String, AirportData.Definition> airportDefinitions =
                AirportData.all().stream()
                        .collect(Collectors.toMap(
                                AirportData.Definition::code,
                                Function.identity()
                        ));

        Map<String, AirlineData.Definition> airlineDefinitions =
                AirlineData.all().stream()
                        .collect(Collectors.toMap(
                                AirlineData.Definition::code,
                                Function.identity()
                        ));

        Map<String, AircraftData.Definition> aircraftDefinitions =
                AircraftData.all().stream()
                        .collect(Collectors.toMap(
                                AircraftData.Definition::name,
                                Function.identity()
                        ));

        Map<String, Airport> airports = createAirports();
        Map<String, Airline> airlines = createAirlines();

        List<Flight> flights = new ArrayList<>();
        List<FlightCabin> cabins = new ArrayList<>();

        for (RouteData.Definition route : RouteData.all()) {

            Airport departure = Objects.requireNonNull(
                    airports.get(route.departureCode()),
                    "Unknown airport: " + route.departureCode()
            );

            Airport arrival = Objects.requireNonNull(
                    airports.get(route.arrivalCode()),
                    "Unknown airport: " + route.arrivalCode()
            );

            Airline airline = Objects.requireNonNull(
                    airlines.get(route.airlineCode()),
                    "Unknown airline: " + route.airlineCode()
            );

            AircraftData.Definition aircraft =
                    Objects.requireNonNull(
                            aircraftDefinitions.get(route.aircraftType()),
                            "Unknown aircraft: " + route.aircraftType()
                    );

            AirlineData.Definition airlineDefinition =
                    airlineDefinitions.get(route.airlineCode());

            double distance = distanceKm(
                    airportDefinitions.get(route.departureCode()),
                    airportDefinitions.get(route.arrivalCode())
            );

            if (distance > aircraft.rangeKm()) {
                throw new IllegalStateException(
                        "Aircraft range exceeded: "
                                + route.flightNumber()
                                + " " + route.departureCode()
                                + "-" + route.arrivalCode()
                );
            }

            ZoneId departureZone =
                    ZoneId.of(departure.getTimeZone());

            LocalDate firstDate = now.atZone(departureZone)
                    .toLocalDate();

            for (int day = 0; day < DAYS; day++) {

                LocalDate date = firstDate.plusDays(day);

                if (!operatesOn(date, route.flightsPerWeek())) {
                    continue;
                }

                Instant departureTime = date
                        .atTime(route.departureTime())
                        .atZone(departureZone)
                        .toInstant();

                if (!departureTime.isAfter(now)) {
                    continue;
                }

                int duration = calculateDuration(
                        distance,
                        aircraft.name(),
                        random
                );

                Flight flight = Flight.builder()
                        .flightNumber(route.flightNumber())
                        .airline(airline)
                        .departureAirport(departure)
                        .arrivalAirport(arrival)
                        .departureTime(departureTime)
                        .arrivalTime(
                                departureTime.plusSeconds(duration * 60L)
                        )
                        .aircraftType(aircraft.name())
                        .build();

                flights.add(flight);

                createCabins(
                        flight,
                        aircraft,
                        airlineDefinition,
                        distance,
                        day,
                        random,
                        cabins
                );
            }
        }

        flightRepository.saveAll(flights);
        flightCabinRepository.saveAll(cabins);

        createExampleBookings(cabins, now);
    }

    private Map<String, Airport> createAirports() {

        List<Airport> airports = AirportData.all().stream()
                .map(d -> Airport.builder()
                        .iataCode(d.code())
                        .name(d.name())
                        .city(d.city())
                        .country(d.country())
                        .timeZone(d.timeZone())
                        .build())
                .toList();

        return airportRepository.saveAll(airports)
                .stream()
                .collect(Collectors.toMap(
                        Airport::getIataCode,
                        Function.identity()
                ));
    }

    private Map<String, Airline> createAirlines() {

        List<Airline> airlines = AirlineData.all().stream()
                .map(d -> Airline.builder()
                        .iataCode(d.code())
                        .name(d.name())
                        .country(d.country())
                        .build())
                .toList();

        return airlineRepository.saveAll(airlines)
                .stream()
                .collect(Collectors.toMap(
                        Airline::getIataCode,
                        Function.identity()
                ));
    }

    private void createCabins(
            Flight flight,
            AircraftData.Definition aircraft,
            AirlineData.Definition airline,
            double distance,
            int daysUntilDeparture,
            Random random,
            List<FlightCabin> result
    ) {
        double basePrice = calculateBasePrice(distance, random);

        double demandFactor =
                0.8 + random.nextDouble() * 0.8;

        boolean lowCost = airline.priceFactor() < 1.0;

        if (lowCost) {

            int totalCapacity = aircraft.cabins().stream()
                    .mapToInt(AircraftData.CabinDefinition::capacity)
                    .sum();

            result.add(createCabin(
                    flight,
                    CabinClass.ECONOMY,
                    totalCapacity,
                    basePrice,
                    airline.priceFactor(),
                    demandFactor,
                    daysUntilDeparture,
                    random
            ));

            return;
        }

        for (AircraftData.CabinDefinition definition
                : aircraft.cabins()) {

            result.add(createCabin(
                    flight,
                    definition.cabinClass(),
                    definition.capacity(),
                    basePrice,
                    airline.priceFactor(),
                    demandFactor,
                    daysUntilDeparture,
                    random
            ));
        }
    }

    private FlightCabin createCabin(
            Flight flight,
            CabinClass cabinClass,
            int capacity,
            double basePrice,
            double airlineFactor,
            double demandFactor,
            int daysUntilDeparture,
            Random random
    ) {
        double cabinFactor = switch (cabinClass) {
            case ECONOMY -> 1.0;
            case PREMIUM_ECONOMY -> 1.5 + random.nextDouble() * 0.5;
            case BUSINESS -> 2.5 + random.nextDouble() * 1.5;
            case FIRST_CLASS -> 5.0 + random.nextDouble() * 3.0;
        };

        BigDecimal price = BigDecimal.valueOf(
                basePrice
                        * airlineFactor
                        * demandFactor
                        * cabinFactor
        ).setScale(2, RoundingMode.HALF_UP);

        int initialBookedSeats = calculateOccupancy(
                capacity,
                daysUntilDeparture,
                cabinClass,
                random
        );

        return FlightCabin.builder()
                .flight(flight)
                .cabinClass(cabinClass)
                .capacity(capacity)
                .initialBookedSeats(initialBookedSeats)
                .pricePerPassenger(price)
                .build();
    }

    private double calculateBasePrice(
            double distance,
            Random random
    ) {
        double min;
        double max;

        if (distance < 1000) {
            min = 40;
            max = 120;
        } else if (distance < 3000) {
            min = 80;
            max = 250;
        } else if (distance < 6000) {
            min = 180;
            max = 450;
        } else if (distance < 10000) {
            min = 300;
            max = 750;
        } else {
            min = 500;
            max = 1100;
        }

        return min + random.nextDouble() * (max - min);
    }

    private int calculateOccupancy(
            int capacity,
            int days,
            CabinClass cabinClass,
            Random random
    ) {
        int[] dayPoints = {0, 7, 14, 30, 45, 60, 90};

        double[] occupancyPoints = {
                0.90, 0.80, 0.70, 0.55,
                0.40, 0.25, 0.15
        };

        double occupancy = occupancyPoints[
                occupancyPoints.length - 1
                ];

        for (int i = 1; i < dayPoints.length; i++) {

            if (days <= dayPoints[i]) {

                double progress =
                        (double) (days - dayPoints[i - 1])
                                / (dayPoints[i] - dayPoints[i - 1]);

                occupancy =
                        occupancyPoints[i - 1]
                                + progress
                                * (occupancyPoints[i]
                                - occupancyPoints[i - 1]);

                break;
            }
        }

        occupancy += random.nextDouble() * 0.30 - 0.15;

        occupancy *= switch (cabinClass) {
            case ECONOMY -> 1.0;
            case PREMIUM_ECONOMY -> 0.95;
            case BUSINESS -> 0.85;
            case FIRST_CLASS -> 0.70;
        };

        if (days <= 14 && random.nextDouble() < 0.04) {
            occupancy = 1.0;
        }

        occupancy = Math.max(0, Math.min(1, occupancy));

        return (int) Math.round(capacity * occupancy);
    }

    private boolean operatesOn(
            LocalDate date,
            int flightsPerWeek
    ) {
        int day = date.getDayOfWeek().getValue();

        return switch (flightsPerWeek) {
            case 7 -> true;
            case 5 -> day != 2 && day != 6;
            case 4 -> day == 1 || day == 3
                    || day == 5 || day == 7;
            case 3 -> day == 1 || day == 4 || day == 7;
            case 2 -> day == 3 || day == 7;
            case 1 -> day == 5;
            default -> throw new IllegalArgumentException(
                    "Invalid weekly frequency"
            );
        };
    }

    private int calculateDuration(
            double distance,
            String aircraftType,
            Random random
    ) {
        double speed = aircraftType.startsWith("ATR")
                ? 480
                : 820;

        int minutes = (int) Math.round(
                distance / speed * 60
        );

        return Math.max(
                35,
                minutes + 30 + random.nextInt(16)
        );
    }

    private double distanceKm(
            AirportData.Definition from,
            AirportData.Definition to
    ) {
        double lat1 = Math.toRadians(from.latitude());
        double lat2 = Math.toRadians(to.latitude());

        double deltaLat = lat2 - lat1;

        double deltaLon = Math.toRadians(
                to.longitude() - from.longitude()
        );

        double a =
                Math.pow(Math.sin(deltaLat / 2), 2)
                        + Math.cos(lat1)
                        * Math.cos(lat2)
                        * Math.pow(Math.sin(deltaLon / 2), 2);

        return 6371 * 2 * Math.asin(
                Math.sqrt(Math.min(1.0, a))
        );
    }

    private void createExampleBookings(
            List<FlightCabin> cabins,
            Instant now
    ) {
        List<FlightCabin> selected = cabins.stream()
                .filter(c -> c.getCabinClass() == CabinClass.ECONOMY)
                .filter(c -> c.getCapacity()
                        - c.getInitialBookedSeats() >= 4)
                .filter(c -> c.getFlight().getDepartureTime()
                        .isAfter(now.plusSeconds(86400)))
                .sorted(Comparator.comparing(
                        c -> c.getFlight().getDepartureTime()
                ))
                .limit(12)
                .toList();

        String[] names = {
                "Alex Example",
                "Jamie Example",
                "Taylor Example"
        };

        String[] emails = {
                "alex@example.com",
                "jamie@example.com",
                "taylor@example.com"
        };

        List<Booking> bookings = new ArrayList<>();

        for (int i = 0; i < selected.size(); i++) {

            FlightCabin cabin = selected.get(i);

            bookings.add(Booking.builder()
                    .flightCabin(cabin)
                    .bookingReference(
                            String.format(Locale.ROOT, "DE%04d", i + 1)
                    )
                    .contactName(names[i % names.length])
                    .contactEmail(emails[i % emails.length])
                    .passengerCount(1 + i % 4)
                    .bookedPricePerPassenger(
                            cabin.getPricePerPassenger()
                    )
                    .bookingTime(now)
                    .status(i % 4 == 0
                            ? BookingStatus.CANCELLED
                            : BookingStatus.CONFIRMED)
                    .build());
        }

        bookingRepository.saveAll(bookings);
    }
}
package se.lexicon.flightbooking_api.seed;

import org.junit.jupiter.api.Test;

import java.time.ZoneId;
import java.util.HashSet;
import java.util.Set;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

class SeedDataTest {

    @Test
    void airportDefinitionsShouldBeValid() {

        Set<String> codes = new HashSet<>();

        for (AirportData.Definition airport : AirportData.all()) {

            assertThat(airport.code()).hasSize(3);
            assertThat(codes.add(airport.code())).isTrue();

            assertThat(airport.latitude())
                    .isBetween(-90.0, 90.0);

            assertThat(airport.longitude())
                    .isBetween(-180.0, 180.0);

            assertThat(ZoneId.of(airport.timeZone()))
                    .isNotNull();
        }

        assertThat(codes).hasSize(100);
    }

    @Test
    void airlineDefinitionsShouldBeValid() {

        Set<String> codes = new HashSet<>();

        for (AirlineData.Definition airline : AirlineData.all()) {

            assertThat(airline.code()).hasSize(2);
            assertThat(codes.add(airline.code())).isTrue();
            assertThat(airline.priceFactor()).isPositive();
        }

        assertThat(codes).hasSize(30);
    }

    @Test
    void aircraftDefinitionsShouldBeValid() {

        Set<String> names = new HashSet<>();

        for (AircraftData.Definition aircraft : AircraftData.all()) {

            assertThat(names.add(aircraft.name())).isTrue();
            assertThat(aircraft.rangeKm()).isPositive();
            assertThat(aircraft.cabins()).isNotEmpty();

            aircraft.cabins().forEach(cabin ->
                    assertThat(cabin.capacity()).isPositive()
            );

            assertThat(aircraft.cabins())
                    .extracting(AircraftData.CabinDefinition::cabinClass)
                    .doesNotHaveDuplicates();
        }

        assertThat(names).hasSize(15);
    }

    @Test
    void routeDefinitionsShouldReferenceExistingData() {

        Set<String> airportCodes = AirportData.all().stream()
                .map(AirportData.Definition::code)
                .collect(Collectors.toSet());

        Set<String> airlineCodes = AirlineData.all().stream()
                .map(AirlineData.Definition::code)
                .collect(Collectors.toSet());

        Set<String> aircraftNames = AircraftData.all().stream()
                .map(AircraftData.Definition::name)
                .collect(Collectors.toSet());

        Set<String> flightNumbers = new HashSet<>();

        for (RouteData.Definition route : RouteData.all()) {

            assertThat(airportCodes)
                    .contains(route.departureCode());

            assertThat(airportCodes)
                    .contains(route.arrivalCode());

            assertThat(route.departureCode())
                    .isNotEqualTo(route.arrivalCode());

            assertThat(airlineCodes)
                    .contains(route.airlineCode());

            assertThat(aircraftNames)
                    .contains(route.aircraftType());

            assertThat(route.flightsPerWeek())
                    .isBetween(1, 7);

            assertThat(flightNumbers.add(route.flightNumber()))
                    .isTrue();
        }

        assertThat(RouteData.all().size())
                .isGreaterThanOrEqualTo(300);
    }
}
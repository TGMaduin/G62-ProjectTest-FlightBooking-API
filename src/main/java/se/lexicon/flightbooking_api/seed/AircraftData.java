package se.lexicon.flightbooking_api.seed;

import se.lexicon.flightbooking_api.enums.CabinClass;

import java.util.ArrayList;
import java.util.List;

public final class AircraftData {

    private AircraftData() {
    }

    public record CabinDefinition(
            CabinClass cabinClass,
            int capacity
    ) {
    }

    public record Definition(
            String name,
            int rangeKm,
            List<CabinDefinition> cabins
    ) {
    }

    public static List<Definition> all() {
        return List.of(
                aircraft("ATR 72-600", 1500, 72, 0, 0, 0),
                aircraft("Embraer E190", 4500, 88, 0, 12, 0),
                aircraft("Embraer E195-E2", 4800, 108, 0, 12, 0),
                aircraft("Airbus A220-300", 6000, 120, 0, 18, 0),
                aircraft("Airbus A319", 6500, 120, 0, 12, 0),
                aircraft("Airbus A320", 6000, 150, 0, 18, 0),
                aircraft("Airbus A320neo", 6300, 156, 0, 18, 0),
                aircraft("Airbus A321neo", 7400, 190, 0, 24, 0),
                aircraft("Boeing 737-800", 5400, 162, 0, 12, 0),
                aircraft("Boeing 737 MAX 8", 6500, 162, 0, 16, 0),
                aircraft("Airbus A330-300", 11000, 220, 28, 30, 0),
                aircraft("Airbus A350-900", 15000, 240, 32, 36, 0),
                aircraft("Boeing 787-9", 14000, 220, 28, 30, 0),
                aircraft("Boeing 777-300ER", 13500, 280, 32, 42, 8),
                aircraft("Airbus A380-800", 15000, 400, 40, 60, 14)
        );
    }

    private static Definition aircraft(
            String name,
            int rangeKm,
            int economy,
            int premiumEconomy,
            int business,
            int first
    ) {
        List<CabinDefinition> cabins = new ArrayList<>();

        addCabin(cabins, CabinClass.ECONOMY, economy);
        addCabin(cabins, CabinClass.PREMIUM_ECONOMY, premiumEconomy);
        addCabin(cabins, CabinClass.BUSINESS, business);
        addCabin(cabins, CabinClass.FIRST_CLASS, first);

        return new Definition(
                name,
                rangeKm,
                List.copyOf(cabins)
        );
    }

    private static void addCabin(
            List<CabinDefinition> cabins,
            CabinClass cabinClass,
            int capacity
    ) {
        if (capacity > 0) {
            cabins.add(new CabinDefinition(
                    cabinClass,
                    capacity
            ));
        }
    }
}
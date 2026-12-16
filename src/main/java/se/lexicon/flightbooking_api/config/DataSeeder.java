package se.lexicon.flightbooking_api.config;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import se.lexicon.flightbooking_api.repository.*;
import se.lexicon.flightbooking_api.seed.FlightDataGenerator;

@Component
@Profile("!test")
@RequiredArgsConstructor
@Slf4j
public class DataSeeder implements CommandLineRunner {

    private final FlightDataGenerator flightDataGenerator;

    private final AirportRepository airportRepository;
    private final AirlineRepository airlineRepository;
    private final FlightRepository flightRepository;
    private final FlightCabinRepository flightCabinRepository;
    private final BookingRepository bookingRepository;

    @Override
    @Transactional
    public void run(String... args) {

        if (flightRepository.count() > 0) {
            log.info("Flight dataset already exists. Skipping generation.");
            printStatistics();
            return;
        }

        if (airportRepository.count() > 0
                || airlineRepository.count() > 0
                || flightCabinRepository.count() > 0
                || bookingRepository.count() > 0) {

            throw new IllegalStateException(
                    "Incomplete flight dataset detected. "
                            + "Check the database before generating data."
            );
        }

        log.info("Generating simulated flight dataset...");

        long start = System.currentTimeMillis();

        flightDataGenerator.generate();

        long elapsed = System.currentTimeMillis() - start;

        log.info(
                "Flight dataset generated in {} ms",
                elapsed
        );

        printStatistics();
    }

    private void printStatistics() {

        log.info("========== FLIGHT DATASET ==========");
        log.info("Airports: {}", airportRepository.count());
        log.info("Airlines: {}", airlineRepository.count());
        log.info("Flights: {}", flightRepository.count());
        log.info("Cabins: {}", flightCabinRepository.count());
        log.info("Bookings: {}", bookingRepository.count());
        log.info("====================================");
    }
}
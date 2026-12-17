package se.lexicon.flightbooking_api.repository;

import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import se.lexicon.flightbooking_api.dto.flight.*;
import se.lexicon.flightbooking_api.entity.FlightCabin;
import se.lexicon.flightbooking_api.enums.BookingStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.*;

@Repository
@RequiredArgsConstructor
public class FlightSearchRepository {

    private final EntityManager entityManager;

    private static final String FROM = """
             FROM FlightCabin c
             JOIN c.flight f
             JOIN f.departureAirport dep
             JOIN f.arrivalAirport arr
             JOIN f.airline al
            """;

    private static final String FETCH_FROM = """
             FROM FlightCabin c
             JOIN FETCH c.flight f
             JOIN FETCH f.departureAirport dep
             JOIN FETCH f.arrivalAirport arr
             JOIN FETCH f.airline al
            """;

    private static final String AVAILABLE_SEATS = """
            (
                c.capacity - c.initialBookedSeats -
                COALESCE(
                    (
                        SELECT SUM(b.passengerCount)
                        FROM Booking b
                        WHERE b.flightCabin = c
                        AND b.status = :confirmedStatus
                    ), 0
                )
            )
            """;

    public FlightSearchResponseDTO search(
            FlightSearchRequestDTO request
    ) {

        SearchConditions conditions = buildConditions(
                request,
                request.isIncludeSoldOut()
        );

        String hql =
                "SELECT c, " + AVAILABLE_SEATS
                        + FETCH_FROM
                        + conditions.where()
                        + " ORDER BY " + orderBy(request)
                        + ", c.id ASC";

        var query = entityManager.createQuery(
                hql,
                Object[].class
        );

        bindParameters(query, conditions.parameters());

        query.setFirstResult(
                Math.multiplyExact(
                        request.getPage(),
                        request.getSize()
                )
        );

        query.setMaxResults(request.getSize());

        List<FlightSearchResultDTO> content =
                query.getResultList().stream()
                        .map(row -> FlightSearchResultDTO.from(
                                (FlightCabin) row[0],
                                ((Number) row[1]).intValue(),
                                request.getPassengerCount()
                        ))
                        .toList();

        var countQuery = entityManager.createQuery(
                "SELECT COUNT(c)" + FROM + conditions.where(),
                Long.class
        );

        Map<String, Object> countParameters =
                new HashMap<>(conditions.parameters());

        if (request.isIncludeSoldOut()) {
            countParameters.remove("confirmedStatus");
        }

        bindParameters(countQuery, countParameters);

        long totalElements = countQuery.getSingleResult();

        int totalPages = (int) Math.ceil(
                (double) totalElements / request.getSize()
        );

        return new FlightSearchResponseDTO(
                content,
                request.getPage(),
                request.getSize(),
                totalElements,
                totalPages,
                request.getPage() == 0,
                request.getPage() + 1 >= totalPages
        );
    }

    public List<CalendarPriceDTO> calendar(
            FlightSearchRequestDTO request
    ) {

        SearchConditions conditions =
                buildConditions(request, false);

        String hql = """
                SELECT
                    CAST(f.departureLocalTime AS LocalDate),
                    MIN(c.pricePerPassenger),
                    COUNT(c)
                """
                + FROM
                + conditions.where()
                + """
                 GROUP BY CAST(f.departureLocalTime AS LocalDate)
                 ORDER BY CAST(f.departureLocalTime AS LocalDate)
                """;

        var query = entityManager.createQuery(
                hql,
                Object[].class
        );

        bindParameters(query, conditions.parameters());

        Map<LocalDate, CalendarPriceDTO> results =
                new HashMap<>();

        for (Object[] row : query.getResultList()) {

            LocalDate date = (LocalDate) row[0];
            BigDecimal price = (BigDecimal) row[1];
            long count = ((Number) row[2]).longValue();

            results.put(
                    date,
                    new CalendarPriceDTO(
                            date,
                            price,
                            price.multiply(
                                    BigDecimal.valueOf(
                                            request.getPassengerCount()
                                    )
                            ),
                            "EUR",
                            count
                    )
            );
        }

        return request.getDepartureDateFrom()
                .datesUntil(
                        request.getDepartureDateTo().plusDays(1)
                )
                .map(date -> results.getOrDefault(
                        date,
                        new CalendarPriceDTO(
                                date,
                                null,
                                null,
                                "EUR",
                                0
                        )
                ))
                .toList();
    }

    private SearchConditions buildConditions(
            FlightSearchRequestDTO request,
            boolean includeSoldOut
    ) {

        List<String> conditions = new ArrayList<>();
        Map<String, Object> parameters = new HashMap<>();

        parameters.put(
                "confirmedStatus",
                BookingStatus.CONFIRMED
        );

        conditions.add("f.departureTime > :now");
        parameters.put("now", Instant.now());

        conditions.add("c.cabinClass = :cabinClass");
        parameters.put("cabinClass", request.getCabinClass());

        addLocation(
                conditions,
                parameters,
                "dep",
                "departure",
                request.getDeparture()
        );

        addLocation(
                conditions,
                parameters,
                "arr",
                "destination",
                request.getDestination()
        );

        conditions.add(
                "f.departureLocalTime >= :dateFrom"
        );

        parameters.put(
                "dateFrom",
                request.getDepartureDateFrom().atStartOfDay()
        );

        conditions.add(
                "f.departureLocalTime < :dateTo"
        );

        parameters.put(
                "dateTo",
                request.getDepartureDateTo()
                        .plusDays(1)
                        .atStartOfDay()
        );

        if (!includeSoldOut) {

            conditions.add(
                    AVAILABLE_SEATS + " >= :passengerCount"
            );

            parameters.put(
                    "passengerCount",
                    request.getPassengerCount()
            );
        }

        if (request.getMaxPricePerPassenger() != null) {

            conditions.add(
                    "c.pricePerPassenger <= :maxPrice"
            );

            parameters.put(
                    "maxPrice",
                    request.getMaxPricePerPassenger()
            );
        }

        if (request.getMaxTotalPrice() != null) {

            conditions.add(
                    "c.pricePerPassenger * :groupSize <= :maxTotal"
            );

            parameters.put(
                    "groupSize",
                    request.getPassengerCount()
            );

            parameters.put(
                    "maxTotal",
                    request.getMaxTotalPrice()
            );
        }

        if (request.getMaxDurationMinutes() != null) {

            conditions.add(
                    "f.durationMinutes <= :maxDuration"
            );

            parameters.put(
                    "maxDuration",
                    request.getMaxDurationMinutes()
            );
        }

        if (hasText(request.getAircraftType())) {

            conditions.add(
                    "LOWER(f.aircraftType) = :aircraftType"
            );

            parameters.put(
                    "aircraftType",
                    normalize(request.getAircraftType())
            );
        }

        if (request.getAirlines() != null
                && !request.getAirlines().isEmpty()) {

            conditions.add("""
                    (
                        LOWER(al.iataCode) IN :airlines
                        OR LOWER(al.name) IN :airlines
                    )
                    """);

            parameters.put(
                    "airlines",
                    request.getAirlines().stream()
                            .map(this::normalize)
                            .toList()
            );
        }

        if (request.getExcludedAirlines() != null
                && !request.getExcludedAirlines().isEmpty()) {

            conditions.add("""
                    (
                        LOWER(al.iataCode) NOT IN :excludedAirlines
                        AND LOWER(al.name) NOT IN :excludedAirlines
                    )
                    """);

            parameters.put(
                    "excludedAirlines",
                    request.getExcludedAirlines().stream()
                            .map(this::normalize)
                            .toList()
            );
        }

        addTimeRange(
                conditions,
                parameters,
                "f.departureLocalTime",
                "departureTime",
                request.getDepartureTimeFrom(),
                request.getDepartureTimeTo()
        );

        addTimeRange(
                conditions,
                parameters,
                "f.arrivalLocalTime",
                "arrivalTime",
                request.getArrivalTimeFrom(),
                request.getArrivalTimeTo()
        );

        return new SearchConditions(
                " WHERE " + String.join(" AND ", conditions),
                parameters
        );
    }

    private void addLocation(
            List<String> conditions,
            Map<String, Object> parameters,
            String alias,
            String parameter,
            String value
    ) {

        if (!hasText(value)) {
            return;
        }

        conditions.add("""
                (
                    LOWER(%1$s.iataCode) = :%2$s
                    OR LOWER(%1$s.city) = :%2$s
                    OR LOWER(%1$s.country) = :%2$s
                    OR LOWER(%1$s.name) = :%2$s
                )
                """.formatted(alias, parameter));

        parameters.put(parameter, normalize(value));
    }

    private void addTimeRange(
            List<String> conditions,
            Map<String, Object> parameters,
            String field,
            String parameter,
            LocalTime from,
            LocalTime to
    ) {

        String expression =
                "CAST(" + field + " AS LocalTime)";

        if (from != null && to != null) {

            String operator =
                    from.isAfter(to) ? " OR " : " AND ";

            conditions.add(
                    "("
                            + expression + " >= :" + parameter + "From"
                            + operator
                            + expression + " <= :" + parameter + "To"
                            + ")"
            );

            parameters.put(parameter + "From", from);
            parameters.put(parameter + "To", to);

        } else if (from != null) {

            conditions.add(
                    expression + " >= :" + parameter + "From"
            );

            parameters.put(parameter + "From", from);

        } else if (to != null) {

            conditions.add(
                    expression + " <= :" + parameter + "To"
            );

            parameters.put(parameter + "To", to);
        }
    }

    private String orderBy(
            FlightSearchRequestDTO request
    ) {

        return switch (request.getSortBy()) {
            case PRICE_ASC ->
                    "c.pricePerPassenger ASC";

            case PRICE_DESC ->
                    "c.pricePerPassenger DESC";

            case DEPARTURE_ASC ->
                    "f.departureTime ASC";

            case DEPARTURE_DESC ->
                    "f.departureTime DESC";

            case ARRIVAL_ASC ->
                    "f.arrivalTime ASC";

            case DURATION_ASC ->
                    "f.durationMinutes ASC";

            case AVAILABILITY_DESC ->
                    AVAILABLE_SEATS + " DESC";
        };
    }

    private void bindParameters(
            Query query,
            Map<String, Object> parameters
    ) {

        parameters.forEach(query::setParameter);
    }

    private String normalize(String value) {

        return value.trim().toLowerCase(Locale.ROOT);
    }

    private boolean hasText(String value) {

        return value != null && !value.isBlank();
    }

    private record SearchConditions(
            String where,
            Map<String, Object> parameters
    ) {
    }
}
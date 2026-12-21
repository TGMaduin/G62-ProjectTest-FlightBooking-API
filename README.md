# Flight Reservation API

Final individual project for the Lexicon Java Fullstack course. A Spring Boot REST API for searching simulated direct flights, reserving seats by cabin class, managing bookings and interacting with an OpenAI-powered assistant.

**Frontend:** [flight-reservation-ui](https://github.com/TGMaduin/flight-reservation-ui)

## Project background

This project was developed as the final individual project of the
Lexicon Java Fullstack course, based on a starter project provided
by instructor Simon Elbrink.

My contributions include redesigning the reservation domain model,
implementing seat-based booking and cancellation, advanced flight
search and filtering, AI integration with backend-controlled action
confirmation, realistic simulated flight data, and comprehensive
automated testing.

Original starter project:
[SimonElbrink/G62-ProjectTest-FlightBooking-API](https://github.com/SimonElbrink/G62-ProjectTest-FlightBooking-API).

## Technology

- Java 25, Spring Boot 4.0.4, Spring Data JPA and Jakarta Validation
- Spring AI 2.0.3 with the configured OpenAI chat model
- MySQL for local application data; H2 for automated tests
- Maven Wrapper, Swagger/OpenAPI, JUnit and Mockito

## Run locally

Requirements: Java 25, a running MySQL server (or Docker), and an OpenAI API key. The frontend is a separate repository.

1. Clone this repository and open it in your IDE.
2. Start MySQL. The default JDBC URL uses port 3306 and database `flight_reservation_db`. You can reuse an existing local MySQL server or create a fresh container.
3. Set environment variables in the Spring Boot run configuration or terminal (never commit real credentials):

   | Variable | Required | Default |
      | --- | --- | --- |
   | `OPENAI_API_KEY` | Yes, for application startup and chat | None |
   | `DB_PASSWORD` | Yes, for the configured MySQL account | None |
   | `DB_USERNAME` | No | `root` |
   | `DB_URL` | No | `jdbc:mysql://localhost:3306/flight_reservation_db?createDatabaseIfNotExist=true&useSSL=true&serverTimezone=UTC` |

   If you need a fresh Docker database, choose a local password and set `DB_PASSWORD` first. The following PowerShell command creates a new container; skip it if you already have MySQL running on port 3306.

   ```powershell
   docker run --name flight-reservation-mysql -e "MYSQL_ROOT_PASSWORD=$env:DB_PASSWORD" -e MYSQL_DATABASE=flight_reservation_db -p 127.0.0.1:3306:3306 -d mysql:8.4
   ```

4. Start the application from IntelliJ or from a terminal that has the required environment variables:

   ```powershell
   .\mvnw.cmd spring-boot:run
   ```

   On macOS/Linux: `./mvnw spring-boot:run`.

5. Open [Swagger UI](http://localhost:8080/swagger-ui.html). The API documentation is also available at `/v3/api-docs`.

The application seeds simulated flight data for a 90-day period starting at the time of initial generation. This may take a little while on the first startup. An existing complete dataset is reused; starting the app normally does not reset bookings or roll the simulated schedule forward. Use a fresh database through `DB_URL` if you intentionally want a new schedule later; keep any existing data you wish to retain.

The dataset uses realistic airports, carrier names, aircraft categories, routes and time zones, but itineraries, prices and availability are simulated. No live airline or payment service is contacted.

## Reservation model

```mermaid
erDiagram
    AIRLINE ||--o{ FLIGHT : operates
    AIRPORT ||--o{ FLIGHT : departure
    AIRPORT ||--o{ FLIGHT : arrival
    FLIGHT ||--o{ FLIGHT_CABIN : has
    FLIGHT_CABIN ||--o{ BOOKING : reserved_by
```

A flight represents one scheduled departure; several bookings can reserve seats in its cabins. Available seats equal capacity minus simulated initially occupied seats and confirmed passenger counts. A cancelled booking remains in the history and its seats become available again. Prices use EUR and BigDecimal. Flight times are stored as instants (UTC) along with local times at the corresponding airports.

Booking and cancellation operations use a transactional cabin lock. The expected price and current seat inventory are checked before a booking is saved.

## Endpoints

| Method | Path | Purpose |
| --- | --- | --- |
| GET | `/api/airports?query=...` | Search airport catalog |
| GET | `/api/airlines` | Airline catalog |
| GET | `/api/flights/aircraft-types` | Aircraft types |
| GET | `/api/flights/search` | Filter and page search results |
| GET | `/api/flights/calendar` | Lowest available daily prices |
| GET | `/api/flights/{id}?passengerCount=1` | Flight and cabin details |
| POST | `/api/bookings` | Reserve seats |
| GET | `/api/bookings?email=...` | Find reservations; optional status filter |
| GET | `/api/bookings/{reference}?email=...` | Find a specific reservation |
| PATCH | `/api/bookings/{reference}/cancel` | Cancel a reservation using contact email |
| POST | `/api/chat` | Send a message to the AI assistant |
| POST | `/api/chat/confirm` | Confirm or decline a prepared action |

The original whole-flight reservation endpoints have been replaced by the flight and cabin search and booking API above. Search requires origin and destination (airport, city or country); explicit destination exploration is allowed from one specific departure airport. Search supports date ranges up to 90 days, traveller count, cabin class, prices, airline preferences, aircraft type, local times, duration, sorting and pagination. Use `includeSoldOut=true` to include unavailable cabins.

Example search (choose a future date inside your generated dataset):

```text
GET /api/flights/search?departure=CPH&destination=London&departureDateFrom=2026-12-22&departureDateTo=2026-12-22&passengerCount=3&cabinClass=ECONOMY&sortBy=PRICE_ASC&page=0&size=20
```

Additional examples: `flight-search.http`, `booking.http`, `chat.http`. Adjust dates, references and IDs to actual results. Swagger or an HTTP client can also be used.

## AI assistant

The React chat sends a message and a session ID to `ChatController`. `ChatService` uses Spring AI's ChatClient, an application-specific system prompt and a maximum 20-message conversation window. The AI uses Java tools to read real data from the simulated database and to prepare booking or cancellation requests.

The AI cannot directly create or cancel reservations. A prepared action is held in memory with a unique action ID and a five-minute expiry. The frontend presents the information returned by the backend and submits a separate confirmation request. The server verifies the session, action ID and expiry, consumes the action once and calls BookingService only when confirmed. A new chat message invalidates the previous pending action. Separate conversation IDs prevent chat history from being shared between tabs.

Structured flight results, cabin details, bookings and pending actions are returned alongside the assistant's text. The interface displays them as cards. Replies use the user's language where possible. A successful confirmation notifies the currently mounted frontend page to reload its active search.

## Automated tests

```powershell
.\mvnw.cmd clean test
```

Tests use the `test` profile, H2 in memory, and a placeholder OpenAI key. AI-oriented unit tests mock the client or tools, while controller tests check real application routes and persistence without making paid AI calls. They cover search, calendar prices, domain relationships, inventory, booking and cancellation, validation, confirmation and tool handling. The seed generator is disabled for this profile.

## Scope and limitations

- Educational demonstration, without payment, assigned seat numbers, connecting flights or return booking.
- Booking lookup uses contact email, not authenticated accounts; this is not production-grade authorization.
- Chat history and pending actions are in memory. Restarting the backend clears conversations.
- Use fictional contact information for testing: the chat uses OpenAI and sends relevant message/context data to the external model provider.
- Local development only; no deployment or production security setup is included.
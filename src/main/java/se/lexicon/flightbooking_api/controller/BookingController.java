package se.lexicon.flightbooking_api.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import se.lexicon.flightbooking_api.dto.booking.*;
import se.lexicon.flightbooking_api.enums.BookingStatus;
import se.lexicon.flightbooking_api.service.BookingService;

import java.util.List;

@RestController
@RequestMapping("/api/bookings")
@RequiredArgsConstructor
@Tag(name = "Bookings", description = "Flight reservation and cancellation operations")
public class BookingController {

    private final BookingService bookingService;

    @Operation(summary = "Create a booking")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BookingDTO createBooking(@Valid @RequestBody BookingRequestDTO request) {
        return bookingService.createBooking(request);
    }

    @Operation(summary = "Find bookings by email")
    @GetMapping
    public List<BookingDTO> findBookings(
            @RequestParam String email,
            @RequestParam(required = false) BookingStatus status
    ) {
        return bookingService.findByEmail(email, status);
    }

    @Operation(summary = "Find a specific booking")
    @GetMapping("/{reference}")
    public BookingDTO findBooking(
            @PathVariable String reference,
            @RequestParam String email
    ) {
        return bookingService.findByReference(reference, email);
    }

    @Operation(summary = "Cancel a booking")
    @PatchMapping("/{reference}/cancel")
    public BookingDTO cancelBooking(
            @PathVariable String reference,
            @Valid @RequestBody BookingContactDTO request
    ) {
        return bookingService.cancelBooking(reference, request.email());
    }
}
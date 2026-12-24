package com.selassies.table.controller;

import com.selassies.table.dto.BookingEventResponse;
import com.selassies.table.dto.BookingRequest;
import com.selassies.table.dto.BookingResponse;
import com.selassies.table.model.IdempotencyKey;
import com.selassies.table.service.BookingCreation;
import com.selassies.table.service.BookingService;
import jakarta.validation.Valid;
import java.net.URI;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

/** Serves the booking endpoints under {@code /api/bookings}. */
@RestController
@RequestMapping("/api/bookings")
public class BookingController implements BookingApi {

    static final String REPLAYED_HEADER = "Idempotent-Replayed";

    private final BookingService bookingService;

    public BookingController(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    /**
     * Creates a booking. The header is optional here only so that a missing key is reported in
     * the usual error shape by {@link IdempotencyKey#of}; a request without it is refused.
     */
    @Override
    @PostMapping
    public ResponseEntity<BookingResponse> create(
            @RequestHeader(name = IdempotencyKey.HEADER, required = false) String idempotencyKey,
            @Valid @RequestBody BookingRequest request) {
        IdempotencyKey key = IdempotencyKey.of(idempotencyKey);
        BookingCreation creation = bookingService.create(key, request);
        BookingResponse booking = creation.booking();
        ResponseEntity.BodyBuilder response = ResponseEntity.created(locationOf(booking));
        if (creation.replayed()) {
            response.header(REPLAYED_HEADER, Boolean.TRUE.toString());
        }
        return response.body(booking);
    }

    @Override
    @GetMapping("/{id}")
    public BookingResponse get(@PathVariable Long id) {
        return bookingService.get(id);
    }

    @Override
    @GetMapping
    public List<BookingResponse> list(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return bookingService.list(date);
    }

    /** Cancels the booking. Nothing is removed; repeating the call is safe. */
    @Override
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> cancel(@PathVariable Long id) {
        bookingService.cancel(id);
        return ResponseEntity.noContent().build();
    }

    @Override
    @GetMapping("/{id}/history")
    public List<BookingEventResponse> history(@PathVariable Long id) {
        return bookingService.history(id);
    }

    private static URI locationOf(BookingResponse booking) {
        return ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(booking.id()).toUri();
    }
}

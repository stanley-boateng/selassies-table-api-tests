package com.selassies.table.controller;

import com.selassies.table.dto.ReservationRequest;
import com.selassies.table.dto.ReservationResponse;
import com.selassies.table.service.ReservationService;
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
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

/**
 * Serves the existing /api/reservations routes. New clients should use /api/bookings, which
 * is retry-safe and keeps history.
 */
@RestController
@RequestMapping("/api/reservations")
public class ReservationController implements ReservationApi {

    private final ReservationService service;

    public ReservationController(ReservationService service) {
        this.service = service;
    }

    /** Returns all reservations, or only those on {@code date} when it is given. */
    @Override
    @GetMapping
    public List<ReservationResponse> list(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate date) {
        return service.list(date);
    }

    /** Returns the reservation with this id, or 404 Not Found if there is none. */
    @Override
    @GetMapping("/{id}")
    public ReservationResponse get(@PathVariable Long id) {
        return service.get(id);
    }

    /**
     * Makes a reservation and answers 201 Created with its URL in the Location header. Answers
     * 404 Not Found for an unknown table and 409 Conflict when the slot is already held.
     */
    @Override
    @PostMapping
    public ResponseEntity<ReservationResponse> create(
            @Valid @RequestBody ReservationRequest request) {
        ReservationResponse created = service.create(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    /**
     * Overwrites the reservation with this id. Answers 404 Not Found for an unknown reservation
     * or table and 409 Conflict when the new slot is already held.
     */
    @Override
    @PutMapping("/{id}")
    public ReservationResponse update(
            @PathVariable Long id, @Valid @RequestBody ReservationRequest request) {
        return service.update(id, request);
    }

    /** Deletes the reservation with this id and answers 204 No Content, or 404 if unknown. */
    @Override
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}

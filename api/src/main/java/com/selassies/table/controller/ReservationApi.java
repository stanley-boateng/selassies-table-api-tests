package com.selassies.table.controller;

import static org.springframework.http.MediaType.APPLICATION_JSON_VALUE;

import com.selassies.table.dto.ReservationRequest;
import com.selassies.table.dto.ReservationResponse;
import com.selassies.table.model.Seating;
import com.selassies.table.web.GlobalExceptionHandler.ApiError;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.LocalDate;
import java.util.List;
import org.springframework.http.ResponseEntity;

/**
 * The documented contract of the existing /api/reservations routes; {@link
 * ReservationController}. These routes are not retry-safe and keep no history: new clients
 * should use /api/bookings.
 */
@Tag(name = "Reservations (existing)")
interface ReservationApi {

    String SLOT_TAKEN = "SLOT_TAKEN: the table is held within " + Seating.HOURS
            + " hours of this time by a booking or another reservation";

    @Operation(summary = "List reservations, optionally on one date")
    @ApiResponse(responseCode = "200", description = "The reservations")
    @ApiResponse(responseCode = "400", description = "VALIDATION_FAILED: date not yyyy-MM-dd",
            content = @Content(mediaType = APPLICATION_JSON_VALUE,
                    schema = @Schema(implementation = ApiError.class)))
    List<ReservationResponse> list(LocalDate date);

    @Operation(summary = "Fetch one reservation")
    @ApiResponse(responseCode = "200", description = "The reservation")
    @ApiResponse(responseCode = "404", description = "NOT_FOUND: no reservation with this id",
            content = @Content(mediaType = APPLICATION_JSON_VALUE,
                    schema = @Schema(implementation = ApiError.class)))
    ReservationResponse get(Long id);

    @Operation(summary = "Make a reservation")
    @ApiResponse(responseCode = "201", description = "Made",
            headers = @Header(name = "Location", description = "URL of the reservation"))
    @ApiResponse(responseCode = "400", description = "VALIDATION_FAILED: see fields",
            content = @Content(mediaType = APPLICATION_JSON_VALUE,
                    schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "404", description = "NOT_FOUND: the table does not exist",
            content = @Content(mediaType = APPLICATION_JSON_VALUE,
                    schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "409", description = SLOT_TAKEN,
            content = @Content(mediaType = APPLICATION_JSON_VALUE,
                    schema = @Schema(implementation = ApiError.class)))
    ResponseEntity<ReservationResponse> create(ReservationRequest request);

    @Operation(summary = "Change a reservation",
            description = "Overwrites it; the earlier version is not kept.")
    @ApiResponse(responseCode = "200", description = "The changed reservation")
    @ApiResponse(responseCode = "400", description = "VALIDATION_FAILED: see fields",
            content = @Content(mediaType = APPLICATION_JSON_VALUE,
                    schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "404", description = "NOT_FOUND: no such reservation or table",
            content = @Content(mediaType = APPLICATION_JSON_VALUE,
                    schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "409", description = SLOT_TAKEN,
            content = @Content(mediaType = APPLICATION_JSON_VALUE,
                    schema = @Schema(implementation = ApiError.class)))
    ReservationResponse update(Long id, ReservationRequest request);

    @Operation(summary = "Delete a reservation", description = "Removes it from storage.")
    @ApiResponse(responseCode = "204", description = "Deleted")
    @ApiResponse(responseCode = "404", description = "NOT_FOUND: no reservation with this id",
            content = @Content(mediaType = APPLICATION_JSON_VALUE,
                    schema = @Schema(implementation = ApiError.class)))
    ResponseEntity<Void> delete(Long id);
}

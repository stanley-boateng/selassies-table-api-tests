package com.selassies.table.controller;

import static org.springframework.http.MediaType.APPLICATION_JSON_VALUE;

import com.selassies.table.dto.BookingEventResponse;
import com.selassies.table.dto.BookingRequest;
import com.selassies.table.dto.BookingResponse;
import com.selassies.table.model.IdempotencyKey;
import com.selassies.table.model.Seating;
import com.selassies.table.service.SeatingPolicy;
import com.selassies.table.web.GlobalExceptionHandler.ApiError;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.LocalDate;
import java.util.List;
import org.springframework.http.ResponseEntity;

/** The documented contract of /api/bookings; {@link BookingController} implements it. */
@Tag(name = "Bookings", description = "Retry-safe table bookings with history")
interface BookingApi {

    @Operation(summary = "Book a table",
            description = "Safe to retry: resend with the same Idempotency-Key and the same body"
                    + " and the first outcome is returned, never a second booking.",
            parameters = @Parameter(name = IdempotencyKey.HEADER, in = ParameterIn.HEADER,
                    required = true, description = "A new unique value, such as a UUID, per"
                    + " booking attempt; 1 to " + IdempotencyKey.MAX_LENGTH + " characters",
                    schema = @Schema(type = "string", maxLength = IdempotencyKey.MAX_LENGTH)))
    @ApiResponse(responseCode = "201", description = "Booked, or a retry of a request that"
            + " already booked",
            headers = {
                @Header(name = "Location", description = "URL of the booking"),
                @Header(name = BookingController.REPLAYED_HEADER,
                        description = "true when this answers a retry; absent on the first"
                                + " success",
                        schema = @Schema(type = "string", allowableValues = "true"))})
    @ApiResponse(responseCode = "400", description = "VALIDATION_FAILED: missing key, invalid"
            + " field, body not JSON, party not 1 to " + BookingRequest.MAX_PARTY_SIZE
            + ", date in the past or over " + SeatingPolicy.HORIZON_DAYS + " days ahead,"
            + " or start after " + SeatingPolicy.LAST_SEATING_HOUR + ":00; see fields",
            content = @Content(mediaType = APPLICATION_JSON_VALUE,
                    schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "404", description = "NOT_FOUND: the table does not exist",
            content = @Content(mediaType = APPLICATION_JSON_VALUE,
                    schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "409", description = "SLOT_TAKEN: the table is booked within "
            + Seating.HOURS + " hours of this time. REQUEST_IN_PROGRESS: the first request with"
            + " this key is still running; retry after Retry-After seconds",
            headers = @Header(name = "Retry-After", description = "Sent with REQUEST_IN_PROGRESS",
                    schema = @Schema(type = "integer")),
            content = @Content(mediaType = APPLICATION_JSON_VALUE,
                    schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "410", description = "BOOKING_CANCELLED: this key booked a"
            + " table that has since been cancelled",
            content = @Content(mediaType = APPLICATION_JSON_VALUE,
                    schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "422", description = "KEY_REUSED: the key was used with a"
            + " different body. PARTY_TOO_LARGE: the party does not fit the table",
            content = @Content(mediaType = APPLICATION_JSON_VALUE,
                    schema = @Schema(implementation = ApiError.class)))
    ResponseEntity<BookingResponse> create(@Parameter(hidden = true) String idempotencyKey,
                                           BookingRequest request);

    @Operation(summary = "Read a confirmed booking")
    @ApiResponse(responseCode = "200", description = "The booking")
    @ApiResponse(responseCode = "404", description = "NOT_FOUND: no booking with this id",
            content = @Content(mediaType = APPLICATION_JSON_VALUE,
                    schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "410", description = "BOOKING_CANCELLED: the booking was"
            + " cancelled; its history is still readable",
            content = @Content(mediaType = APPLICATION_JSON_VALUE,
                    schema = @Schema(implementation = ApiError.class)))
    BookingResponse get(Long id);

    @Operation(summary = "List the confirmed bookings on a date, by time")
    @ApiResponse(responseCode = "200", description = "The bookings; empty when there are none")
    @ApiResponse(responseCode = "400", description = "VALIDATION_FAILED: date missing or not"
            + " yyyy-MM-dd",
            content = @Content(mediaType = APPLICATION_JSON_VALUE,
                    schema = @Schema(implementation = ApiError.class)))
    List<BookingResponse> list(LocalDate date);

    @Operation(summary = "Cancel a booking",
            description = "A soft delete: the booking is marked cancelled and its slot freed."
                    + " Repeating the call is safe.")
    @ApiResponse(responseCode = "204", description = "Cancelled, or already cancelled")
    @ApiResponse(responseCode = "404", description = "NOT_FOUND: no booking with this id",
            content = @Content(mediaType = APPLICATION_JSON_VALUE,
                    schema = @Schema(implementation = ApiError.class)))
    ResponseEntity<Void> cancel(Long id);

    @Operation(summary = "A booking's history, oldest first",
            description = "CREATED and CANCELLED events, each with the booking as it was then."
                    + " Readable for cancelled bookings too.")
    @ApiResponse(responseCode = "200", description = "The events")
    @ApiResponse(responseCode = "404", description = "NOT_FOUND: no booking with this id",
            content = @Content(mediaType = APPLICATION_JSON_VALUE,
                    schema = @Schema(implementation = ApiError.class)))
    List<BookingEventResponse> history(Long id);
}

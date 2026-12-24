package com.selassies.table.controller;

import static org.springframework.http.MediaType.APPLICATION_JSON_VALUE;

import com.selassies.table.dto.AvailabilityQuery;
import com.selassies.table.dto.BookingRequest;
import com.selassies.table.dto.TableResponse;
import com.selassies.table.model.Seating;
import com.selassies.table.service.SeatingPolicy;
import com.selassies.table.web.GlobalExceptionHandler.ApiError;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;

/** The documented contract of the availability lookup; {@link AvailabilityController}. */
@Tag(name = "Tables")
interface AvailabilityApi {

    @Operation(summary = "Find free tables for a party",
            description = "Tables free for the " + Seating.HOURS + "-hour seating and big"
                    + " enough for the party,"
                    + " smallest first. A snapshot: booking a listed table can still get 409.")
    @ApiResponse(responseCode = "200", description = "The free tables; empty when none fits")
    @ApiResponse(responseCode = "400", description = "VALIDATION_FAILED: a parameter is missing"
            + " or malformed, the time is past, over " + SeatingPolicy.HORIZON_DAYS
            + " days ahead or after " + SeatingPolicy.LAST_SEATING_HOUR + ":00, or partySize"
            + " is not 1 to " + BookingRequest.MAX_PARTY_SIZE,
            content = @Content(mediaType = APPLICATION_JSON_VALUE,
                    schema = @Schema(implementation = ApiError.class)))
    List<TableResponse> freeTables(AvailabilityQuery query);
}

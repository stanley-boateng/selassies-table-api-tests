package com.selassies.table.controller;

import static org.springframework.http.MediaType.APPLICATION_JSON_VALUE;

import com.selassies.table.dto.TableRequest;
import com.selassies.table.dto.TableResponse;
import com.selassies.table.web.GlobalExceptionHandler.ApiError;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.http.ResponseEntity;

/** The documented contract of the existing /api/tables routes; {@link TableController}. */
@Tag(name = "Tables")
interface TableApi {

    @Operation(summary = "List the tables")
    @ApiResponse(responseCode = "200", description = "The tables")
    List<TableResponse> list();

    @Operation(summary = "Fetch one table")
    @ApiResponse(responseCode = "200", description = "The table")
    @ApiResponse(responseCode = "404", description = "NOT_FOUND: no table with this id",
            content = @Content(mediaType = APPLICATION_JSON_VALUE,
                    schema = @Schema(implementation = ApiError.class)))
    TableResponse get(Long id);

    @Operation(summary = "Add a table")
    @ApiResponse(responseCode = "201", description = "Added",
            headers = @Header(name = "Location", description = "URL of the table"))
    @ApiResponse(responseCode = "400", description = "VALIDATION_FAILED: see fields",
            content = @Content(mediaType = APPLICATION_JSON_VALUE,
                    schema = @Schema(implementation = ApiError.class)))
    ResponseEntity<TableResponse> create(TableRequest request);

    @Operation(summary = "Change a table")
    @ApiResponse(responseCode = "200", description = "The changed table")
    @ApiResponse(responseCode = "400", description = "VALIDATION_FAILED: see fields",
            content = @Content(mediaType = APPLICATION_JSON_VALUE,
                    schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "404", description = "NOT_FOUND: no table with this id",
            content = @Content(mediaType = APPLICATION_JSON_VALUE,
                    schema = @Schema(implementation = ApiError.class)))
    TableResponse update(Long id, TableRequest request);

    @Operation(summary = "Remove a table",
            description = "Removes it even when bookings or reservations still use it.")
    @ApiResponse(responseCode = "204", description = "Removed")
    @ApiResponse(responseCode = "404", description = "NOT_FOUND: no table with this id",
            content = @Content(mediaType = APPLICATION_JSON_VALUE,
                    schema = @Schema(implementation = ApiError.class)))
    ResponseEntity<Void> delete(Long id);
}

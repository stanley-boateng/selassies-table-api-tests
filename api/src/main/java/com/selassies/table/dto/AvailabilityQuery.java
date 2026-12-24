package com.selassies.table.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;
import java.time.LocalTime;
import org.springframework.format.annotation.DateTimeFormat;

/** The query parameters of GET /api/tables/availability. */
public record AvailabilityQuery(
        @NotNull @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
        @NotNull @DateTimeFormat(pattern = "HH:mm") @Schema(type = "string", example = "19:30")
        LocalTime time,
        @NotNull @Min(1) @Max(BookingRequest.MAX_PARTY_SIZE) Integer partySize) {
}

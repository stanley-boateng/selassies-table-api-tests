package com.selassies.table.dto;

import static com.selassies.table.dto.InputLimits.MAX_TEXT_LENGTH;
import static com.selassies.table.dto.InputLimits.MIN_TEXT_LENGTH;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * A request to add or change a table; it needs a label, an area and at least one seat. A table
 * seats no more than the largest party that can book.
 */
public record TableRequest(
        @NotBlank @Size(min = MIN_TEXT_LENGTH, max = MAX_TEXT_LENGTH) String label,
        @Min(1) @Max(BookingRequest.MAX_PARTY_SIZE) int seats,
        @NotBlank @Size(min = MIN_TEXT_LENGTH, max = MAX_TEXT_LENGTH) String area) {
}

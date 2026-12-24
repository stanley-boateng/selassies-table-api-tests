package com.selassies.table.dto;

import static com.selassies.table.dto.InputLimits.MAX_TEXT_LENGTH;
import static com.selassies.table.dto.InputLimits.MIN_TEXT_LENGTH;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.time.LocalTime;

/** A request to make or change a reservation through the existing /api/reservations routes. */
public record ReservationRequest(
        @NotNull Long tableId,
        @NotNull LocalDate date,
        @NotNull LocalTime time,
        @Min(1) @Max(BookingRequest.MAX_PARTY_SIZE) int partySize,
        @NotBlank @Size(min = MIN_TEXT_LENGTH, max = MAX_TEXT_LENGTH) String guestName,
        @NotBlank @Size(min = MIN_TEXT_LENGTH, max = MAX_TEXT_LENGTH) String phone) {
}

package com.selassies.table.dto;

import static com.selassies.table.dto.InputLimits.MAX_TEXT_LENGTH;
import static com.selassies.table.dto.InputLimits.MIN_TEXT_LENGTH;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.time.LocalTime;

/**
 * A request to book a table. Guest name and phone are trimmed on arrival, so a stray space
 * from a form does not make a retry look like a different request. Both are bounded: they are
 * kept with the booking, its idempotency record and its history.
 */
public record BookingRequest(
        @NotNull Long tableId,
        @NotNull LocalDate date,
        @NotNull @Schema(type = "string", example = "19:30") LocalTime time,
        @NotNull @Min(1) @Max(MAX_PARTY_SIZE) Integer partySize,
        @NotBlank @Size(min = MIN_TEXT_LENGTH, max = MAX_TEXT_LENGTH) String guestName,
        @NotBlank @Pattern(regexp = PHONE_PATTERN, message = PHONE_RULE) String phone) {

    /**
     * The largest party taken in one booking or availability lookup. An assumption on the
     * owner's behalf, well above the largest table, to be confirmed by her.
     */
    public static final int MAX_PARTY_SIZE = 20;

    /**
     * The phone is how the restaurant reaches a guest, so it must look diallable from Accra: a
     * national number (0, then a network or area code that never starts with 0) or an
     * international one (+, then a country code, which never starts with 0). 7 to 15 digits
     * in all, the E.164 maximum, with single spaces between them. It does not prove the number
     * exists.
     */
    private static final String PHONE_PATTERN =
            "0[1-9](?: ?[0-9]){5,13}|\\+[1-9](?: ?[0-9]){6,14}";
    private static final String PHONE_RULE = "must be 7 to 15 digits, starting with 0 and a"
            + " non-zero digit, or with + and a country code; single spaces are allowed";

    public BookingRequest {
        guestName = strip(guestName);
        phone = strip(phone);
    }

    private static String strip(String value) {
        return value == null ? null : value.strip();
    }
}

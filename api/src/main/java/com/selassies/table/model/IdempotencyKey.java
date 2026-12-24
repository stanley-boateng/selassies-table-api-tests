package com.selassies.table.model;

import com.selassies.table.exception.InvalidRequestException;

/** The client's name for one booking attempt, sent in the Idempotency-Key header. */
public record IdempotencyKey(String value) {

    public static final String HEADER = "Idempotency-Key";
    public static final int MAX_LENGTH = 255;

    /**
     * Checks the header value as received.
     *
     * @throws InvalidRequestException if the value is missing, blank or longer than 255
     *     characters
     */
    public static IdempotencyKey of(String headerValue) {
        if (headerValue == null || headerValue.isBlank()) {
            throw new InvalidRequestException(HEADER, "is required and must not be blank");
        }
        if (headerValue.length() > MAX_LENGTH) {
            throw new InvalidRequestException(HEADER,
                    "must be at most " + MAX_LENGTH + " characters");
        }
        return new IdempotencyKey(headerValue);
    }
}

package com.selassies.table.model;

/**
 * What the server remembers about one Idempotency-Key. The requested booking (unsaved, no id)
 * is the request's fingerprint: records compare by value, so a retry whose JSON differs only in
 * spacing or field order still matches.
 */
public record IdempotencyRecord(
        String key,
        Booking requestedBooking,
        IdempotencyState state,
        Long bookingId) {

    /** Returns the record of a key whose first request has just started. */
    public static IdempotencyRecord inProgress(String key, Booking requestedBooking) {
        return new IdempotencyRecord(key, requestedBooking, IdempotencyState.IN_PROGRESS, null);
    }

    /** Returns a copy of this record marked completed with the booking it created. */
    public IdempotencyRecord completed(Long createdBookingId) {
        return new IdempotencyRecord(key, requestedBooking, IdempotencyState.COMPLETED,
                createdBookingId);
    }

    /** Returns a copy of this record marked failed, so the key may be tried again. */
    public IdempotencyRecord failed() {
        return new IdempotencyRecord(key, requestedBooking, IdempotencyState.FAILED, null);
    }

    /** Tells whether a retry asks for the same booking as the first request. */
    public boolean matches(Booking otherRequestedBooking) {
        return requestedBooking.equals(otherRequestedBooking);
    }

    /** Tells whether the first request with this key is still running. */
    public boolean isInProgress() {
        return state == IdempotencyState.IN_PROGRESS;
    }

    /** Tells whether the first request with this key failed. */
    public boolean isFailed() {
        return state == IdempotencyState.FAILED;
    }
}

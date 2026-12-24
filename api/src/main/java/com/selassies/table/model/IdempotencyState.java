package com.selassies.table.model;

/** How far the request first sent with an Idempotency-Key has got. */
public enum IdempotencyState {
    /** The first request is still running; a retry must wait. */
    IN_PROGRESS,
    /** The booking was created; a retry gets it back. */
    COMPLETED,
    /** The first request failed and saved nothing; a retry with the same request runs again. */
    FAILED
}

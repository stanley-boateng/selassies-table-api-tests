package com.selassies.table.exception;

/**
 * Thrown when a request arrives while an earlier one with the same Idempotency-Key is still
 * being processed; answered with 409 Conflict and a Retry-After header.
 */
public class RequestInProgressException extends RuntimeException {

    /** Creates the exception for the key whose request is still running. */
    public RequestInProgressException(String key) {
        super(messageFor(key));
    }

    /** Creates the exception for the key whose request is still running, keeping what caused it. */
    public RequestInProgressException(String key, Throwable cause) {
        super(messageFor(key), cause);
    }

    private static String messageFor(String key) {
        return "A request with Idempotency-Key " + key + " is still being processed";
    }
}

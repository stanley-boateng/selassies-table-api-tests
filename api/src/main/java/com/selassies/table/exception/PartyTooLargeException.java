package com.selassies.table.exception;

/**
 * Thrown when a party has more guests than the requested table seats; answered with 422
 * Unprocessable Content.
 */
public class PartyTooLargeException extends RuntimeException {

    /** Creates the exception with a message naming what was refused. */
    public PartyTooLargeException(String message) {
        super(message);
    }

    /** Creates the exception with its message, keeping what caused it. */
    public PartyTooLargeException(String message, Throwable cause) {
        super(message, cause);
    }
}

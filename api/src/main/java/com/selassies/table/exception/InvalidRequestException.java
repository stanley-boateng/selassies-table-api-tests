package com.selassies.table.exception;

/**
 * Thrown when input is well formed but breaks a rule; answered with 400 Bad Request and the
 * field concerned.
 */
public class InvalidRequestException extends RuntimeException {

    private final String field;

    /** Creates the exception for the named field with a message saying what is wrong. */
    public InvalidRequestException(String field, String message) {
        super(message);
        this.field = field;
    }

    /** Creates the exception for the named field, keeping what caused it. */
    public InvalidRequestException(String field, String message, Throwable cause) {
        super(message, cause);
        this.field = field;
    }

    /** Returns the name of the field the client must correct. */
    public String getField() {
        return field;
    }
}

package com.selassies.table.exception;

/**
 * Thrown when a booking, reservation or table with the given id does not exist; answered with
 * 404 Not Found.
 */
public class NotFoundException extends RuntimeException {

    /** Creates the exception with a message naming what was refused. */
    public NotFoundException(String message) {
        super(message);
    }

    /** Creates the exception with its message, keeping what caused it. */
    public NotFoundException(String message, Throwable cause) {
        super(message, cause);
    }
}

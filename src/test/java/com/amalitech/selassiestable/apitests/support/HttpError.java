package com.amalitech.selassiestable.apitests.support;

/** The error statuses the API answers with, and the reason phrase it puts in {@code error}. */
public enum HttpError {
    BAD_REQUEST(400, "Bad Request"),
    NOT_FOUND(404, "Not Found"),
    METHOD_NOT_ALLOWED(405, "Method Not Allowed"),
    CONFLICT(409, "Conflict"),
    GONE(410, "Gone"),
    UNSUPPORTED_MEDIA_TYPE(415, "Unsupported Media Type"),
    UNPROCESSABLE_CONTENT(422, "Unprocessable Content");

    private final int status;
    private final String reasonPhrase;

    HttpError(int status, String reasonPhrase) {
        this.status = status;
        this.reasonPhrase = reasonPhrase;
    }

    /** The HTTP status code. */
    public int status() {
        return status;
    }

    /** The standard reason phrase for the status. */
    public String reasonPhrase() {
        return reasonPhrase;
    }
}

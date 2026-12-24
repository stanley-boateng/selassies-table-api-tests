package com.amalitech.selassiestable.apitests.support;

import java.net.HttpURLConnection;

/** The error statuses the API answers with, and the reason phrase it puts in {@code error}. */
public enum HttpError {
    BAD_REQUEST(HttpURLConnection.HTTP_BAD_REQUEST, "Bad Request"),
    NOT_FOUND(HttpURLConnection.HTTP_NOT_FOUND, "Not Found"),
    METHOD_NOT_ALLOWED(HttpURLConnection.HTTP_BAD_METHOD, "Method Not Allowed"),
    CONFLICT(HttpURLConnection.HTTP_CONFLICT, "Conflict"),
    GONE(HttpURLConnection.HTTP_GONE, "Gone"),
    UNSUPPORTED_MEDIA_TYPE(HttpURLConnection.HTTP_UNSUPPORTED_TYPE, "Unsupported Media Type"),
    UNPROCESSABLE_CONTENT(Status.UNPROCESSABLE_CONTENT, "Unprocessable Content");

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

    /** Status codes that {@link HttpURLConnection} has no constant for. */
    private static final class Status {
        private static final int UNPROCESSABLE_CONTENT = 422;
    }
}

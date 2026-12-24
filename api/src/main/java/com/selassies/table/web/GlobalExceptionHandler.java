package com.selassies.table.web;

import com.selassies.table.exception.BookingCancelledException;
import com.selassies.table.exception.IdempotencyKeyReusedException;
import com.selassies.table.exception.InvalidRequestException;
import com.selassies.table.exception.NotFoundException;
import com.selassies.table.exception.PartyTooLargeException;
import com.selassies.table.exception.RequestInProgressException;
import com.selassies.table.exception.SlotTakenException;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.exc.InvalidFormatException;
import tools.jackson.databind.exc.MismatchedInputException;

/**
 * Turns every exception that leaves a controller into an {@link ApiError} response, with the
 * HTTP status that matches the failure.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger LOG = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    /** Seconds a client should wait before retrying a request that is still being processed. */
    static final String RETRY_AFTER_SECONDS = "1";
    private static final String BODY_FIELD = "body";

    /**
     * The one error shape for every endpoint. {@code code} is a stable, machine-readable reason;
     * {@code fields} holds one message per invalid input field.
     */
    public record ApiError(Instant timestamp, int status, String error, String code,
                           String message, Map<String, String> fields) {

        static ApiError of(HttpStatus status, String code, String message) {
            return new ApiError(Instant.now(), status.value(), status.getReasonPhrase(), code,
                    message, Map.of());
        }

        ApiError withFields(Map<String, String> invalidFields) {
            return new ApiError(timestamp, status, error, code, message, invalidFields);
        }
    }

    /** Answers 404 NOT_FOUND for an unknown id. */
    @ExceptionHandler(NotFoundException.class)
    public ResponseEntity<ApiError> notFound(NotFoundException ex) {
        return respond(ApiError.of(HttpStatus.NOT_FOUND, "NOT_FOUND", ex.getMessage()));
    }

    /** Answers 410 BOOKING_CANCELLED for a booking that was cancelled. */
    @ExceptionHandler(BookingCancelledException.class)
    public ResponseEntity<ApiError> cancelled(BookingCancelledException ex) {
        return respond(ApiError.of(HttpStatus.GONE, "BOOKING_CANCELLED", ex.getMessage()));
    }

    /** Answers 400 VALIDATION_FAILED with one message per field that broke a constraint. */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiError> invalid(MethodArgumentNotValidException ex) {
        Map<String, String> fields = new LinkedHashMap<>();
        ex.getBindingResult().getFieldErrors()
                .forEach(fieldError -> fields.put(fieldError.getField(), problemWith(fieldError)));
        return respond(ApiError.of(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", "Invalid request")
                .withFields(fields));
    }

    /**
     * A body that cannot be read. A value Jackson could not map is reported against its field,
     * like any other invalid field. The cause is Jackson's own exception: its root cause would be
     * the parser's, such as a DateTimeParseException, which no longer knows the field.
     */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiError> unreadableBody(HttpMessageNotReadableException ex) {
        if (ex.getCause() instanceof MismatchedInputException mismatch) {
            return fieldOf(mismatch)
                    .map(field -> badRequest(field, problemWithValue(mismatch)))
                    .orElseGet(() -> badRequest(BODY_FIELD, "must be a JSON object"));
        }
        return badRequest(BODY_FIELD, "must be valid JSON");
    }

    /** Answers 400 VALIDATION_FAILED for a required query parameter left out. */
    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ApiError> missingParameter(MissingServletRequestParameterException ex) {
        return badRequest(ex.getParameterName(), "is required");
    }

    /** Answers 400 VALIDATION_FAILED for a query or path value of the wrong type. */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiError> malformedParameter(MethodArgumentTypeMismatchException ex) {
        return badRequest(ex.getName(), "has an invalid value: " + ex.getValue());
    }

    /** Answers 400 VALIDATION_FAILED for input that breaks a business rule. */
    @ExceptionHandler(InvalidRequestException.class)
    public ResponseEntity<ApiError> invalidRequest(InvalidRequestException ex) {
        return badRequest(ex.getField(), ex.getMessage());
    }

    /** Answers 422 KEY_REUSED for a key sent again with a different request. */
    @ExceptionHandler(IdempotencyKeyReusedException.class)
    public ResponseEntity<ApiError> keyReused(IdempotencyKeyReusedException ex) {
        return respond(
                ApiError.of(HttpStatus.UNPROCESSABLE_CONTENT, "KEY_REUSED", ex.getMessage()));
    }

    /** Answers 422 PARTY_TOO_LARGE for a party the table cannot seat. */
    @ExceptionHandler(PartyTooLargeException.class)
    public ResponseEntity<ApiError> partyTooLarge(PartyTooLargeException ex) {
        return respond(
                ApiError.of(HttpStatus.UNPROCESSABLE_CONTENT, "PARTY_TOO_LARGE", ex.getMessage()));
    }

    /** Answers 409 SLOT_TAKEN for a seating that overlaps one already held. */
    @ExceptionHandler(SlotTakenException.class)
    public ResponseEntity<ApiError> slotTaken(SlotTakenException ex) {
        return respond(ApiError.of(HttpStatus.CONFLICT, "SLOT_TAKEN", ex.getMessage()));
    }

    /** Answers 409 REQUEST_IN_PROGRESS with a Retry-After header. */
    @ExceptionHandler(RequestInProgressException.class)
    public ResponseEntity<ApiError> requestInProgress(RequestInProgressException ex) {
        ApiError body = ApiError.of(HttpStatus.CONFLICT, "REQUEST_IN_PROGRESS", ex.getMessage());
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .header(HttpHeaders.RETRY_AFTER, RETRY_AFTER_SECONDS)
                .body(body);
    }

    /** A value that could not be converted gets a plain message, not Spring's type names. */
    private static String problemWith(FieldError error) {
        if (error.isBindingFailure()) {
            return "has an invalid value: " + error.getRejectedValue();
        }
        return error.getDefaultMessage();
    }

    /** The innermost named field on the path to the bad value, if there is one. */
    private static Optional<String> fieldOf(MismatchedInputException mismatch) {
        return mismatch.getPath().stream()
                .map(JacksonException.Reference::getPropertyName)
                .filter(Objects::nonNull)
                .reduce((outer, inner) -> inner);
    }

    private static String problemWithValue(MismatchedInputException mismatch) {
        if (mismatch instanceof InvalidFormatException invalid) {
            return "has an invalid value: " + invalid.getValue();
        }
        return "is missing or has the wrong type";
    }

    /**
     * The last resort, so no error leaves the API in another shape. Spring's own exceptions
     * (unknown path, wrong method, wrong media type) keep their status and headers; anything
     * else is a fault, logged in full here and reported to the client without its details.
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiError> unhandled(Exception ex) {
        if (ex instanceof ErrorResponse framework) {
            return frameworkError(framework);
        }
        LOG.error("Unexpected error while handling a request", ex);
        return respond(ApiError.of(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR",
                "Unexpected error"));
    }

    private static ResponseEntity<ApiError> frameworkError(ErrorResponse framework) {
        HttpStatus status = HttpStatus.valueOf(framework.getStatusCode().value());
        ApiError body = ApiError.of(status, status.name(), framework.getBody().getDetail());
        return ResponseEntity.status(status).headers(framework.getHeaders()).body(body);
    }

    private static ResponseEntity<ApiError> badRequest(String field, String problem) {
        return respond(ApiError.of(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", "Invalid request")
                .withFields(Map.of(field, problem)));
    }

    private static ResponseEntity<ApiError> respond(ApiError body) {
        return ResponseEntity.status(body.status()).body(body);
    }
}

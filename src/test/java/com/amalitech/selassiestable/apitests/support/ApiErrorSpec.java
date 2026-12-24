package com.amalitech.selassiestable.apitests.support;

import static org.hamcrest.Matchers.blankOrNullString;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.instanceOf;
import static org.hamcrest.Matchers.matchesPattern;
import static org.hamcrest.Matchers.not;

import io.restassured.builder.ResponseSpecBuilder;
import io.restassured.http.ContentType;
import io.restassured.specification.ResponseSpecification;
import java.util.Map;

/**
 * The contract every error response keeps, from {@code ApiError} in the OpenAPI spec:
 * {@code status} matches the HTTP status, {@code error} is its reason phrase, {@code code} is the
 * documented code, {@code message} is not blank, {@code timestamp} is an ISO-8601 date-time and
 * {@code fields} is an object.
 */
public final class ApiErrorSpec {

    private static final String ISO_DATE_TIME = "\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}.*";

    private ApiErrorSpec() {
    }

    /** Expects an error response with the given status and code. */
    public static ResponseSpecification apiError(HttpError error, String code) {
        return new ResponseSpecBuilder()
                .expectStatusCode(error.status())
                .expectContentType(ContentType.JSON)
                .expectBody("status", equalTo(error.status()))
                .expectBody("error", equalTo(error.reasonPhrase()))
                .expectBody("code", equalTo(code))
                .expectBody("message", not(blankOrNullString()))
                .expectBody("timestamp", matchesPattern(ISO_DATE_TIME))
                .expectBody("fields", instanceOf(Map.class))
                .build();
    }
}

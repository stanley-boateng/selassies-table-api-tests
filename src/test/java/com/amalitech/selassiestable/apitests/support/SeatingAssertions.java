package com.amalitech.selassiestable.apitests.support;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.restassured.path.json.JsonPath;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Map;

/**
 * Checks a reservation or booking response field by field against what was sent, as the
 * contract promises. Extra fields are ignored on purpose, so a field the API adds later (for
 * example for the waitlist) does not break these checks.
 */
public final class SeatingAssertions {

    private SeatingAssertions() {
    }

    /** Asserts the response has an id and echoes every field of the request. */
    public static void assertEchoes(Map<String, Object> request, JsonPath response) {
        assertAll("response body",
                () -> assertTrue(response.getLong("id") > 0, "id is a positive number"),
                () -> assertEquals(number(request.get("tableId")), response.getLong("tableId"),
                        "tableId"),
                () -> assertEquals(LocalDate.parse((String) request.get("date")),
                        LocalDate.parse(response.getString("date")), "date"),
                () -> assertEquals(LocalTime.parse((String) request.get("time")),
                        LocalTime.parse(response.getString("time")), "time"),
                () -> assertEquals(number(request.get("partySize")),
                        response.getLong("partySize"), "partySize"),
                () -> assertEquals(request.get("guestName"), response.getString("guestName"),
                        "guestName"),
                () -> assertEquals(request.get("phone"), response.getString("phone"), "phone"));
    }

    private static long number(Object value) {
        return ((Number) value).longValue();
    }
}

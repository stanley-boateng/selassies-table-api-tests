package com.amalitech.selassiestable.apitests.table;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.restassured.path.json.JsonPath;
import java.util.Map;

/** Checks a {@code TableResponse} field by field against the table that was sent. */
final class TableAssertions {

    private TableAssertions() {
    }

    /** Asserts the response has an id and echoes the label, seats and area that were sent. */
    static void assertEchoes(Map<String, Object> request, JsonPath response) {
        int expectedSeats = ((Number) request.get("seats")).intValue();
        assertAll("table body",
                () -> assertTrue(response.getLong("id") > 0, "id is a positive number"),
                () -> assertEquals(request.get("label"), response.getString("label"), "label"),
                () -> assertEquals(expectedSeats, response.getInt("seats"), "seats"),
                () -> assertEquals(request.get("area"), response.getString("area"), "area"));
    }
}

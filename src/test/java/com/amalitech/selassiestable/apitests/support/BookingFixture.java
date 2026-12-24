package com.amalitech.selassiestable.apitests.support;

import static io.restassured.RestAssured.given;

import com.fasterxml.jackson.core.type.TypeReference;
import io.qameta.allure.Step;
import io.restassured.specification.RequestSpecification;
import java.net.HttpURLConnection;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/** Books a table as a precondition, for tests about how other routes respect bookings. */
public class BookingFixture {

    private static final String BASE_BOOKING = "bookings/base-booking.json";

    private final RequestSpecification api;

    /** Creates the fixture for the API behind the given spec. */
    public BookingFixture(RequestSpecification api) {
        this.api = api;
    }

    /** Books the table at the given date and time, with a new idempotency key; returns its id. */
    @Step("Precondition: book table {tableId} on {date} at {time}")
    public long book(long tableId, LocalDate date, LocalTime time) {
        Map<String, Object> booking = new LinkedHashMap<>(
                TestData.read(BASE_BOOKING, new TypeReference<Map<String, Object>>() { }));
        booking.put("tableId", tableId);
        booking.put("date", date.toString());
        booking.put("time", time.toString());
        return given()
                .spec(api)
                .header(ApiContract.IDEMPOTENCY_KEY, UUID.randomUUID().toString())
                .body(TestData.toJson(booking))
                .post(ApiContract.BOOKINGS)
                .then()
                .statusCode(HttpURLConnection.HTTP_CREATED)
                .extract().jsonPath().getLong("id");
    }
}

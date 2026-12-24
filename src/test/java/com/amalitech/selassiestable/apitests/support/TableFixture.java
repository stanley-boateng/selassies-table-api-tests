package com.amalitech.selassiestable.apitests.support;

import static io.restassured.RestAssured.given;

import com.fasterxml.jackson.core.type.TypeReference;
import io.qameta.allure.Step;
import io.restassured.specification.RequestSpecification;
import java.net.HttpURLConnection;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Creates a table for one test, so the test never shares a slot with another test or with the
 * API's seed data.
 */
public class TableFixture {

    private static final String BASE_TABLE = "tables/base-table.json";

    private final RequestSpecification api;

    /** Creates the fixture for the API behind the given spec. */
    public TableFixture(RequestSpecification api) {
        this.api = api;
    }

    /** Adds a table with the given number of seats and returns its id. */
    @Step("Precondition: add a table with {seats} seats")
    public long create(int seats) {
        Map<String, Object> table = new LinkedHashMap<>(
                TestData.read(BASE_TABLE, new TypeReference<Map<String, Object>>() { }));
        table.put("seats", seats);
        return given()
                .spec(api)
                .body(TestData.toJson(table))
                .post(ApiContract.TABLES)
                .then()
                .statusCode(HttpURLConnection.HTTP_CREATED)
                .extract().jsonPath().getLong("id");
    }
}

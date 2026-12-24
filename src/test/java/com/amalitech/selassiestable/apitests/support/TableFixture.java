package com.amalitech.selassiestable.apitests.support;

import static io.restassured.RestAssured.given;

import io.qameta.allure.Step;
import io.restassured.specification.RequestSpecification;
import java.net.HttpURLConnection;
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
        Map<String, Object> table = TestData.readMap(BASE_TABLE);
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

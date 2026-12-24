package com.amalitech.selassiestable.apitests.support;

import static io.restassured.RestAssured.given;

import io.qameta.allure.Step;
import io.restassured.path.json.JsonPath;
import io.restassured.specification.RequestSpecification;
import java.net.HttpURLConnection;
import java.util.Map;

/**
 * Creates a table for one test, so the test never shares a slot with another test or with the
 * API's seed data, and reads tables back for follow-up checks.
 */
public class TableFixture {

    private static final String BASE_TABLE = "tables/base-table.json";

    private final RequestSpecification api;

    /** Creates the fixture for the API behind the given spec. */
    public TableFixture(RequestSpecification api) {
        this.api = api;
    }

    /** A valid table body from test data with the given number of seats. */
    public Map<String, Object> validBody(int seats) {
        Map<String, Object> table = TestData.readMap(BASE_TABLE);
        table.put("seats", seats);
        return table;
    }

    /** Adds a table with the given number of seats and returns its id. */
    @Step("Precondition: add a table with {seats} seats")
    public long create(int seats) {
        return given()
                .spec(api)
                .body(TestData.toJson(validBody(seats)))
                .post(ApiContract.TABLES)
                .then()
                .statusCode(HttpURLConnection.HTTP_CREATED)
                .extract().jsonPath().getLong("id");
    }

    /** Reads the table, expecting it to exist. */
    @Step("Read table {id}")
    public JsonPath fetch(long id) {
        return given().spec(api).get(ApiContract.TABLE_BY_ID, id)
                .then().statusCode(HttpURLConnection.HTTP_OK)
                .extract().jsonPath();
    }
}

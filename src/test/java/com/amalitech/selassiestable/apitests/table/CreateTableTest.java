package com.amalitech.selassiestable.apitests.table;

import static com.amalitech.selassiestable.apitests.support.ApiErrorSpec.apiError;
import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.hasKey;
import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.amalitech.selassiestable.apitests.support.ApiContract;
import com.amalitech.selassiestable.apitests.support.ApiParameterResolver;
import com.amalitech.selassiestable.apitests.support.FieldCase;
import com.amalitech.selassiestable.apitests.support.HttpError;
import com.amalitech.selassiestable.apitests.support.TableFixture;
import com.amalitech.selassiestable.apitests.support.TestData;
import com.fasterxml.jackson.core.type.TypeReference;
import io.qameta.allure.Description;
import io.qameta.allure.Feature;
import io.qameta.allure.Severity;
import io.qameta.allure.SeverityLevel;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;
import java.net.HttpURLConnection;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

@Feature("Tables")
@ExtendWith(ApiParameterResolver.class)
class CreateTableTest {

    private final RequestSpecification api;
    private final TableFixture tables;

    CreateTableTest(RequestSpecification api) {
        this.api = api;
        this.tables = new TableFixture(api);
    }

    static Stream<FieldCase> validCases() {
        return read("tables/valid-cases.json");
    }

    static Stream<FieldCase> invalidCases() {
        return read("tables/invalid-cases.json");
    }

    @Test
    @DisplayName("TC-TBL-01 Adding a table answers 201 with the new table")
    @Description("POST answers 201 with a Location ending in the new id and a body echoing "
            + "the label, seats and area.")
    @Severity(SeverityLevel.CRITICAL)
    void validTable_isAdded() {
        Map<String, Object> request = tables.validBody(ApiContract.MAX_PARTY_SIZE);

        Response response = postTable(request)
        .then()
                .statusCode(HttpURLConnection.HTTP_CREATED)
                .contentType(ContentType.JSON)
                .extract().response();

        String location = response.header(ApiContract.LOCATION);
        long id = response.jsonPath().getLong("id");
        assertAll(
                () -> TableAssertions.assertEchoes(request, response.jsonPath()),
                () -> assertTrue(location.endsWith(ApiContract.TABLES + "/" + id),
                        "Location " + location + " points at table " + id));
    }

    @Test
    @DisplayName("TC-TBL-01 The Location of a new table returns that table")
    @Description("Following the Location header of a 201 returns the same table body.")
    @Severity(SeverityLevel.NORMAL)
    void newTableLocation_returnsTheSameTable() {
        Response created = postTable(tables.validBody(ApiContract.MAX_PARTY_SIZE))
                .then().statusCode(HttpURLConnection.HTTP_CREATED).extract().response();

        Response fetched = given().spec(api).get(created.header(ApiContract.LOCATION));

        assertAll(
                () -> assertEquals(HttpURLConnection.HTTP_OK, fetched.statusCode(), "status"),
                () -> assertEquals(created.jsonPath().getMap(""), fetched.jsonPath().getMap(""),
                        "body"));
    }

    @ParameterizedTest(name = "TC-TBL-02 [{index}] Invalid table is rejected: {0}")
    @MethodSource("invalidCases")
    @Description("Each missing or invalid field gets 400 VALIDATION_FAILED with the field "
            + "named in 'fields'.")
    @Severity(SeverityLevel.NORMAL)
    void invalidTable_isRejectedWith400(FieldCase invalidCase) {
        Map<String, Object> request =
                invalidCase.applyTo(tables.validBody(ApiContract.MAX_PARTY_SIZE));

        postTable(request)
        .then()
                .spec(apiError(HttpError.BAD_REQUEST, ApiContract.VALIDATION_FAILED))
                .body("fields", hasKey(invalidCase.field()));
    }

    @ParameterizedTest(name = "TC-TBL-03 [{index}] Table at a field limit is added: {0}")
    @MethodSource("validCases")
    @Description("Each valid boundary value (1 and 20 seats, 1 and 100 characters) answers "
            + "201 and is echoed back.")
    @Severity(SeverityLevel.NORMAL)
    void tableAtFieldLimit_isAdded(FieldCase validCase) {
        Map<String, Object> request =
                validCase.applyTo(tables.validBody(ApiContract.MAX_PARTY_SIZE));

        Response response = postTable(request)
        .then()
                .statusCode(HttpURLConnection.HTTP_CREATED)
                .extract().response();

        TableAssertions.assertEchoes(request, response.jsonPath());
    }

    private Response postTable(Map<String, Object> body) {
        return given()
                .spec(api)
                .body(TestData.toJson(body))
        .when()
                .post(ApiContract.TABLES);
    }

    private static Stream<FieldCase> read(String path) {
        return TestData.read(path, new TypeReference<List<FieldCase>>() { }).stream();
    }
}

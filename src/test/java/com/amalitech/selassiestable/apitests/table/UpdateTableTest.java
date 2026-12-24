package com.amalitech.selassiestable.apitests.table;

import static com.amalitech.selassiestable.apitests.support.ApiErrorSpec.apiError;
import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.hasKey;
import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;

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
import io.restassured.path.json.JsonPath;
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
class UpdateTableTest {

    private final RequestSpecification api;
    private final TableFixture tables;

    UpdateTableTest(RequestSpecification api) {
        this.api = api;
        this.tables = new TableFixture(api);
    }

    static Stream<FieldCase> invalidCases() {
        return TestData.read("tables/invalid-cases.json",
                new TypeReference<List<FieldCase>>() { }).stream();
    }

    @Test
    @DisplayName("TC-TBL-20 Changing a table saves the changes")
    @Description("PUT answers 200 with the changed table under the same id, and a later GET "
            + "shows the changes too.")
    @Severity(SeverityLevel.NORMAL)
    void changedTable_isSaved() {
        long id = tables.create(ApiContract.MAX_PARTY_SIZE);
        Map<String, Object> change = TestData.readMap("tables/update-changes.json");

        JsonPath response = given()
                .spec(api)
                .body(TestData.toJson(change))
        .when()
                .put(ApiContract.TABLE_BY_ID, id)
        .then()
                .statusCode(HttpURLConnection.HTTP_OK)
                .extract().jsonPath();

        JsonPath fetched = tables.fetch(id);
        assertAll(
                () -> TableAssertions.assertEchoes(change, response),
                () -> assertEquals(id, response.getLong("id"), "id is unchanged"),
                () -> assertEquals(response.getMap(""), fetched.getMap(""), "GET shows it"));
    }

    @ParameterizedTest(name = "TC-TBL-21 [{index}] Invalid change is rejected: {0}")
    @MethodSource("invalidCases")
    @Description("Each missing or invalid field in a change gets 400 VALIDATION_FAILED with "
            + "the field named in 'fields'.")
    @Severity(SeverityLevel.NORMAL)
    void invalidChange_isRejectedWith400(FieldCase invalidCase) {
        long id = tables.create(ApiContract.MAX_PARTY_SIZE);
        Map<String, Object> change =
                invalidCase.applyTo(tables.validBody(ApiContract.MAX_PARTY_SIZE));

        given()
                .spec(api)
                .body(TestData.toJson(change))
        .when()
                .put(ApiContract.TABLE_BY_ID, id)
        .then()
                .spec(apiError(HttpError.BAD_REQUEST, ApiContract.VALIDATION_FAILED))
                .body("fields", hasKey(invalidCase.field()));
    }

    @Test
    @DisplayName("TC-TBL-21 Changing an unknown table answers 404")
    @Description("A PUT to an id no table has gets 404 NOT_FOUND.")
    @Severity(SeverityLevel.NORMAL)
    void changeOfUnknownTable_answers404() {
        given()
                .spec(api)
                .body(TestData.toJson(tables.validBody(ApiContract.MAX_PARTY_SIZE)))
        .when()
                .put(ApiContract.TABLE_BY_ID, ApiContract.UNKNOWN_ID)
        .then()
                .spec(apiError(HttpError.NOT_FOUND, ApiContract.NOT_FOUND));
    }
}

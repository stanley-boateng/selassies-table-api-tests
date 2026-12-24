package com.amalitech.selassiestable.apitests.table;

import static com.amalitech.selassiestable.apitests.support.ApiErrorSpec.apiError;
import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;

import com.amalitech.selassiestable.apitests.support.ApiContract;
import com.amalitech.selassiestable.apitests.support.ApiParameterResolver;
import com.amalitech.selassiestable.apitests.support.HttpError;
import com.amalitech.selassiestable.apitests.support.TableFixture;
import io.qameta.allure.Description;
import io.qameta.allure.Feature;
import io.qameta.allure.Severity;
import io.qameta.allure.SeverityLevel;
import io.restassured.http.ContentType;
import io.restassured.specification.RequestSpecification;
import java.net.HttpURLConnection;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@Feature("Tables")
@ExtendWith(ApiParameterResolver.class)
class GetTableTest {

    private final RequestSpecification api;
    private final TableFixture tables;

    GetTableTest(RequestSpecification api) {
        this.api = api;
        this.tables = new TableFixture(api);
    }

    @Test
    @DisplayName("TC-TBL-10 Reading a table returns it")
    @Description("GET by id answers 200 with the table's id, label, seats and area.")
    @Severity(SeverityLevel.NORMAL)
    void existingTable_isReturned() {
        Map<String, Object> sent = tables.validBody(ApiContract.MAX_PARTY_SIZE);
        long id = tables.create(ApiContract.MAX_PARTY_SIZE);

        given()
                .spec(api)
        .when()
                .get(ApiContract.TABLE_BY_ID, id)
        .then()
                .statusCode(HttpURLConnection.HTTP_OK)
                .contentType(ContentType.JSON)
                .body("id", equalTo(Math.toIntExact(id)))
                .body("label", equalTo(sent.get("label")))
                .body("seats", equalTo(sent.get("seats")))
                .body("area", equalTo(sent.get("area")));
    }

    @Test
    @DisplayName("TC-TBL-11 Reading an unknown table answers 404")
    @Description("GET of an id no table has gets 404 NOT_FOUND.")
    @Severity(SeverityLevel.NORMAL)
    void unknownTable_answers404() {
        given()
                .spec(api)
        .when()
                .get(ApiContract.TABLE_BY_ID, ApiContract.UNKNOWN_ID)
        .then()
                .spec(apiError(HttpError.NOT_FOUND, ApiContract.NOT_FOUND));
    }
}

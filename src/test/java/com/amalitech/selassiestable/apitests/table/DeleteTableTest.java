package com.amalitech.selassiestable.apitests.table;

import static com.amalitech.selassiestable.apitests.support.ApiErrorSpec.apiError;
import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.emptyString;

import com.amalitech.selassiestable.apitests.support.ApiContract;
import com.amalitech.selassiestable.apitests.support.ApiParameterResolver;
import com.amalitech.selassiestable.apitests.support.HttpError;
import com.amalitech.selassiestable.apitests.support.TableFixture;
import io.qameta.allure.Description;
import io.qameta.allure.Feature;
import io.qameta.allure.Severity;
import io.qameta.allure.SeverityLevel;
import io.restassured.specification.RequestSpecification;
import java.net.HttpURLConnection;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@Feature("Tables")
@ExtendWith(ApiParameterResolver.class)
class DeleteTableTest {

    private final RequestSpecification api;
    private final TableFixture tables;

    DeleteTableTest(RequestSpecification api) {
        this.api = api;
        this.tables = new TableFixture(api);
    }

    @Test
    @DisplayName("TC-TBL-30 Removing a table deletes it")
    @Description("DELETE answers 204 with no body, and a GET of the table afterwards answers "
            + "404.")
    @Severity(SeverityLevel.NORMAL)
    void removedTable_isGone() {
        long id = tables.create(ApiContract.MAX_PARTY_SIZE);

        given()
                .spec(api)
        .when()
                .delete(ApiContract.TABLE_BY_ID, id)
        .then()
                .statusCode(HttpURLConnection.HTTP_NO_CONTENT)
                .body(emptyString());

        given()
                .spec(api)
        .when()
                .get(ApiContract.TABLE_BY_ID, id)
        .then()
                .spec(apiError(HttpError.NOT_FOUND, ApiContract.NOT_FOUND));
    }

    @Test
    @DisplayName("TC-TBL-31 Removing an unknown table answers 404")
    @Description("A DELETE of an id no table has gets 404 NOT_FOUND.")
    @Severity(SeverityLevel.NORMAL)
    void removeOfUnknownTable_answers404() {
        given()
                .spec(api)
        .when()
                .delete(ApiContract.TABLE_BY_ID, ApiContract.UNKNOWN_ID)
        .then()
                .spec(apiError(HttpError.NOT_FOUND, ApiContract.NOT_FOUND));
    }
}

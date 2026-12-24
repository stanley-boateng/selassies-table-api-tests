package com.amalitech.selassiestable.apitests.table;

import static io.restassured.RestAssured.given;
import static io.restassured.RestAssured.withArgs;
import static org.hamcrest.Matchers.equalTo;

import com.amalitech.selassiestable.apitests.support.ApiContract;
import com.amalitech.selassiestable.apitests.support.ApiParameterResolver;
import com.amalitech.selassiestable.apitests.support.TableFixture;
import io.qameta.allure.Description;
import io.qameta.allure.Feature;
import io.qameta.allure.Severity;
import io.qameta.allure.SeverityLevel;
import io.restassured.http.ContentType;
import io.restassured.specification.RequestSpecification;
import java.net.HttpURLConnection;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@Feature("Tables")
@ExtendWith(ApiParameterResolver.class)
class ListTablesTest {

    private static final String COUNT_OF_ID = "findAll { it.id == %d }.size()";

    private final RequestSpecification api;
    private final TableFixture tables;

    ListTablesTest(RequestSpecification api) {
        this.api = api;
        this.tables = new TableFixture(api);
    }

    @Test
    @DisplayName("TC-TBL-10 The table list includes a new table once")
    @Description("GET of all tables answers 200 with a JSON list holding the new table exactly "
            + "once.")
    @Severity(SeverityLevel.NORMAL)
    void tableList_includesNewTableOnce() {
        long id = tables.create(ApiContract.MAX_PARTY_SIZE);

        given()
                .spec(api)
        .when()
                .get(ApiContract.TABLES)
        .then()
                .statusCode(HttpURLConnection.HTTP_OK)
                .contentType(ContentType.JSON)
                .body(COUNT_OF_ID, withArgs(id), equalTo(1));
    }
}

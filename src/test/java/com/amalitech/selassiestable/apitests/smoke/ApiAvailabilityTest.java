package com.amalitech.selassiestable.apitests.smoke;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.instanceOf;

import com.amalitech.selassiestable.apitests.support.ApiContract;
import com.amalitech.selassiestable.apitests.support.ApiParameterResolver;
import io.qameta.allure.Description;
import io.qameta.allure.Severity;
import io.qameta.allure.SeverityLevel;
import io.restassured.http.ContentType;
import io.restassured.specification.RequestSpecification;
import java.net.HttpURLConnection;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(ApiParameterResolver.class)
class ApiAvailabilityTest {

    @Test
    @DisplayName("Entry check: the API is up and lists its tables")
    @Description("Test plan entry criterion: GET /api/tables answers 200 with a JSON list. "
            + "If this fails, every other result in the run is meaningless.")
    @Severity(SeverityLevel.BLOCKER)
    void tablesEndpoint_answersWithJsonList(RequestSpecification api) {
        given()
                .spec(api)
        .when()
                .get(ApiContract.TABLES)
        .then()
                .statusCode(HttpURLConnection.HTTP_OK)
                .contentType(ContentType.JSON)
                .body("$", instanceOf(List.class));
    }
}

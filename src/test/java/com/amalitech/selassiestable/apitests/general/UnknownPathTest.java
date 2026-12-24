package com.amalitech.selassiestable.apitests.general;

import static com.amalitech.selassiestable.apitests.support.ApiErrorSpec.apiError;
import static io.restassured.RestAssured.given;

import com.amalitech.selassiestable.apitests.support.ApiContract;
import com.amalitech.selassiestable.apitests.support.ApiParameterResolver;
import com.amalitech.selassiestable.apitests.support.HttpError;
import io.qameta.allure.Description;
import io.qameta.allure.Feature;
import io.qameta.allure.Severity;
import io.qameta.allure.SeverityLevel;
import io.restassured.specification.RequestSpecification;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@Feature("General")
@ExtendWith(ApiParameterResolver.class)
class UnknownPathTest {

    private static final String UNKNOWN_PATH = "/api/unknown";

    private final RequestSpecification api;

    UnknownPathTest(RequestSpecification api) {
        this.api = api;
    }

    @Test
    @DisplayName("TC-GEN-02 An unknown path answers 404 in the error shape")
    @Description("A path the API does not have gets 404 NOT_FOUND as an ApiError, not a "
            + "framework error page.")
    @Severity(SeverityLevel.MINOR)
    void unknownPath_answers404InErrorShape() {
        given()
                .spec(api)
        .when()
                .get(UNKNOWN_PATH)
        .then()
                .spec(apiError(HttpError.NOT_FOUND, ApiContract.NOT_FOUND));
    }
}

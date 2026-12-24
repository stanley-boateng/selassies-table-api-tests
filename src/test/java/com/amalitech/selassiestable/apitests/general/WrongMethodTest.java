package com.amalitech.selassiestable.apitests.general;

import static com.amalitech.selassiestable.apitests.support.ApiErrorSpec.apiError;
import static io.restassured.RestAssured.given;
import static org.junit.jupiter.api.Assertions.assertEquals;

import com.amalitech.selassiestable.apitests.support.ApiContract;
import com.amalitech.selassiestable.apitests.support.ApiParameterResolver;
import com.amalitech.selassiestable.apitests.support.HttpError;
import io.qameta.allure.Description;
import io.qameta.allure.Feature;
import io.qameta.allure.Severity;
import io.qameta.allure.SeverityLevel;
import io.restassured.specification.RequestSpecification;
import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvFileSource;

@Feature("General")
@ExtendWith(ApiParameterResolver.class)
class WrongMethodTest {

    private static final String LIST_SEPARATOR = "[,\\s]+";

    private final RequestSpecification api;

    WrongMethodTest(RequestSpecification api) {
        this.api = api;
    }

    @ParameterizedTest(name = "TC-GEN-01 [{index}] {0} {1} is not allowed")
    @CsvFileSource(resources = "/testdata/general/wrong-methods.csv", numLinesToSkip = 1)
    @Description("A method a path does not support gets 405 METHOD_NOT_ALLOWED in the error "
            + "shape, and the Allow header lists exactly the methods the path does support.")
    @Severity(SeverityLevel.MINOR)
    void unsupportedMethod_answers405WithAllowHeader(String method, String path,
                                                     String allowedMethods) {
        String allow = given()
                .spec(api)
        .when()
                .request(method, path)
        .then()
                .spec(apiError(HttpError.METHOD_NOT_ALLOWED, ApiContract.METHOD_NOT_ALLOWED))
                .extract().header(ApiContract.ALLOW);

        assertEquals(methods(allowedMethods), methods(allow), "Allow header");
    }

    private static Set<String> methods(String list) {
        return Arrays.stream(list.trim().split(LIST_SEPARATOR)).collect(Collectors.toSet());
    }
}

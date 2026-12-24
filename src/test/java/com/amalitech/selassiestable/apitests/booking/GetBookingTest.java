package com.amalitech.selassiestable.apitests.booking;

import static com.amalitech.selassiestable.apitests.support.ApiErrorSpec.apiError;
import static io.restassured.RestAssured.given;
import static org.junit.jupiter.api.Assertions.assertEquals;

import com.amalitech.selassiestable.apitests.support.ApiContract;
import com.amalitech.selassiestable.apitests.support.ApiParameterResolver;
import com.amalitech.selassiestable.apitests.support.BookingFixture;
import com.amalitech.selassiestable.apitests.support.HttpError;
import com.amalitech.selassiestable.apitests.support.RestaurantCalendar;
import com.amalitech.selassiestable.apitests.support.TableFixture;
import io.qameta.allure.Description;
import io.qameta.allure.Feature;
import io.qameta.allure.Issue;
import io.qameta.allure.Severity;
import io.qameta.allure.SeverityLevel;
import io.restassured.http.ContentType;
import io.restassured.path.json.JsonPath;
import io.restassured.specification.RequestSpecification;
import java.net.HttpURLConnection;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@Feature("Bookings")
@ExtendWith(ApiParameterResolver.class)
class GetBookingTest {

    private static final String NOT_A_NUMBER = "abc";

    private final RequestSpecification api;
    private final TableFixture tables;
    private final BookingFixture bookings;

    GetBookingTest(RequestSpecification api, RestaurantCalendar calendar) {
        this.api = api;
        this.tables = new TableFixture(api);
        this.bookings = new BookingFixture(api, calendar);
    }

    @Test
    @DisplayName("TC-BKG-30 Reading a booking returns it as it was created")
    @Description("GET by id answers 200 with the same body the create returned.")
    @Severity(SeverityLevel.CRITICAL)
    void existingBooking_isReturned() {
        JsonPath created = bookings.book(bookings.slot(tables.create(ApiContract.MAX_PARTY_SIZE)));

        JsonPath result = given()
                .spec(api)
        .when()
                .get(ApiContract.BOOKING_BY_ID, created.getLong("id"))
        .then()
                .statusCode(HttpURLConnection.HTTP_OK)
                .contentType(ContentType.JSON)
                .extract().jsonPath();

        assertEquals(created.getMap(""), result.getMap(""));
    }

    @Test
    @DisplayName("TC-BKG-31 Reading an unknown booking answers 404")
    @Description("GET of an id no booking has gets 404 NOT_FOUND.")
    @Severity(SeverityLevel.NORMAL)
    void unknownBooking_answers404() {
        given()
                .spec(api)
        .when()
                .get(ApiContract.BOOKING_BY_ID, ApiContract.UNKNOWN_ID)
        .then()
                .spec(apiError(HttpError.NOT_FOUND, ApiContract.NOT_FOUND));
    }

    @Test
    @DisplayName("TC-BKG-31 Reading a booking by a malformed id answers 400")
    @Description("GET with an id that is not a number gets 400 VALIDATION_FAILED. Known "
            + "defect DEF-01: the OpenAPI document does not list this 400, so the contract "
            + "check fails this test until the API documents it.")
    @Severity(SeverityLevel.MINOR)
    @Issue("DEF-01")
    @Tag("known-defect")
    void malformedId_isRejectedWith400() {
        given()
                .spec(api)
        .when()
                .get(ApiContract.BOOKING_BY_ID, NOT_A_NUMBER)
        .then()
                .spec(apiError(HttpError.BAD_REQUEST, ApiContract.VALIDATION_FAILED));
    }
}

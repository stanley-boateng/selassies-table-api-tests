package com.amalitech.selassiestable.apitests.reservation;

import static com.amalitech.selassiestable.apitests.support.ApiErrorSpec.apiError;
import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.emptyString;

import com.amalitech.selassiestable.apitests.support.ApiContract;
import com.amalitech.selassiestable.apitests.support.ApiParameterResolver;
import com.amalitech.selassiestable.apitests.support.HttpError;
import com.amalitech.selassiestable.apitests.support.RestaurantCalendar;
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

@Feature("Reservations")
@ExtendWith(ApiParameterResolver.class)
class DeleteReservationTest {

    private static final String ONE_RESERVATION = ApiContract.RESERVATIONS + "/{id}";

    private final RequestSpecification api;
    private final TableFixture tables;
    private final ReservationFixture reservations;

    DeleteReservationTest(RequestSpecification api, RestaurantCalendar calendar) {
        this.api = api;
        this.tables = new TableFixture(api);
        this.reservations = new ReservationFixture(api, calendar);
    }

    @Test
    @DisplayName("TC-RES-30 Deleting a reservation removes it")
    @Description("DELETE answers 204 with no body, and the reservation is gone afterwards: "
            + "a GET answers 404.")
    @Severity(SeverityLevel.CRITICAL)
    void deletedReservation_isGone() {
        long tableId = tables.create(ApiContract.MAX_PARTY_SIZE);
        long id = reservations.create(reservations.validBody(tableId)).getLong("id");

        given()
                .spec(api)
        .when()
                .delete(ONE_RESERVATION, id)
        .then()
                .statusCode(HttpURLConnection.HTTP_NO_CONTENT)
                .body(emptyString());

        given()
                .spec(api)
        .when()
                .get(ONE_RESERVATION, id)
        .then()
                .spec(apiError(HttpError.NOT_FOUND, ApiContract.NOT_FOUND));
    }

    @Test
    @DisplayName("TC-RES-31 Deleting an unknown reservation answers 404")
    @Description("A DELETE of an id no reservation has gets 404 NOT_FOUND in the error shape.")
    @Severity(SeverityLevel.NORMAL)
    void deleteOfUnknownReservation_answers404() {
        given()
                .spec(api)
        .when()
                .delete(ONE_RESERVATION, ApiContract.UNKNOWN_ID)
        .then()
                .spec(apiError(HttpError.NOT_FOUND, ApiContract.NOT_FOUND));
    }
}

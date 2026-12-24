package com.amalitech.selassiestable.apitests.reservation;

import static com.amalitech.selassiestable.apitests.support.ApiErrorSpec.apiError;
import static io.restassured.RestAssured.given;
import static io.restassured.RestAssured.withArgs;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.everyItem;
import static org.junit.jupiter.api.Assertions.assertEquals;

import com.amalitech.selassiestable.apitests.support.ApiContract;
import com.amalitech.selassiestable.apitests.support.ApiParameterResolver;
import com.amalitech.selassiestable.apitests.support.HttpError;
import com.amalitech.selassiestable.apitests.support.RestaurantCalendar;
import com.amalitech.selassiestable.apitests.support.TableFixture;
import io.qameta.allure.Description;
import io.qameta.allure.Feature;
import io.qameta.allure.Severity;
import io.qameta.allure.SeverityLevel;
import io.restassured.http.ContentType;
import io.restassured.path.json.JsonPath;
import io.restassured.specification.RequestSpecification;
import java.net.HttpURLConnection;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvFileSource;

@Feature("Reservations")
@ExtendWith(ApiParameterResolver.class)
class GetReservationTest {

    private static final String ONE_RESERVATION = ApiContract.RESERVATIONS + "/{id}";
    private static final String WITH_ID = "findAll { it.id == %d }.size()";

    private final RequestSpecification api;
    private final TableFixture tables;
    private final ReservationFixture reservations;

    GetReservationTest(RequestSpecification api, RestaurantCalendar calendar) {
        this.api = api;
        this.tables = new TableFixture(api);
        this.reservations = new ReservationFixture(api, calendar);
    }

    @Test
    @DisplayName("TC-RES-10 Fetching a reservation returns it")
    @Description("GET /api/reservations/{id} answers 200 with the same body the create returned.")
    @Severity(SeverityLevel.CRITICAL)
    void existingReservation_isReturned() {
        long tableId = tables.create(ApiContract.MAX_PARTY_SIZE);
        JsonPath created = reservations.create(reservations.validBody(tableId));

        Map<String, Object> result = given()
                .spec(api)
        .when()
                .get(ONE_RESERVATION, created.getLong("id"))
        .then()
                .statusCode(HttpURLConnection.HTTP_OK)
                .contentType(ContentType.JSON)
                .extract().jsonPath().getMap("");

        assertEquals(created.getMap(""), result);
    }

    @Test
    @DisplayName("TC-RES-11 Fetching an unknown reservation answers 404")
    @Description("An id that no reservation has gets 404 NOT_FOUND in the error shape.")
    @Severity(SeverityLevel.NORMAL)
    void unknownReservation_answers404() {
        given()
                .spec(api)
        .when()
                .get(ONE_RESERVATION, ApiContract.UNKNOWN_ID)
        .then()
                .spec(apiError(HttpError.NOT_FOUND, ApiContract.NOT_FOUND));
    }

    @Test
    @DisplayName("TC-RES-12 Listing all reservations includes a new one")
    @Description("GET /api/reservations without a filter lists the new reservation once.")
    @Severity(SeverityLevel.NORMAL)
    void listWithoutFilter_includesNewReservation() {
        long tableId = tables.create(ApiContract.MAX_PARTY_SIZE);
        long id = reservations.create(reservations.validBody(tableId)).getLong("id");

        given()
                .spec(api)
        .when()
                .get(ApiContract.RESERVATIONS)
        .then()
                .statusCode(HttpURLConnection.HTTP_OK)
                .contentType(ContentType.JSON)
                .body(WITH_ID, withArgs(id), equalTo(1));
    }

    @Test
    @DisplayName("TC-RES-12 Listing by date returns only that date, including a new reservation")
    @Description("GET /api/reservations?date= lists the new reservation, and every entry is on "
            + "the requested date.")
    @Severity(SeverityLevel.NORMAL)
    void listByDate_returnsOnlyThatDate() {
        long tableId = tables.create(ApiContract.MAX_PARTY_SIZE);
        long id = reservations.create(reservations.validBody(tableId)).getLong("id");
        String date = reservations.date().toString();

        given()
                .spec(api)
                .queryParam("date", date)
        .when()
                .get(ApiContract.RESERVATIONS)
        .then()
                .statusCode(HttpURLConnection.HTTP_OK)
                .body(WITH_ID, withArgs(id), equalTo(1))
                .body("date", everyItem(equalTo(date)));
    }

    @ParameterizedTest(name = "TC-RES-13 [{index}] Malformed date filter is rejected: {0}")
    @CsvFileSource(resources = "/testdata/reservations/invalid-date-filters.csv",
            numLinesToSkip = 1)
    @Description("A date filter that is not yyyy-MM-dd gets 400 VALIDATION_FAILED.")
    @Severity(SeverityLevel.MINOR)
    void malformedDateFilter_isRejectedWith400(String description, String date) {
        given()
                .spec(api)
                .queryParam("date", date)
        .when()
                .get(ApiContract.RESERVATIONS)
        .then()
                .spec(apiError(HttpError.BAD_REQUEST, ApiContract.VALIDATION_FAILED));
    }
}

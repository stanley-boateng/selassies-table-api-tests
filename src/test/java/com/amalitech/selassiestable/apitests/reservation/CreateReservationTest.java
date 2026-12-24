package com.amalitech.selassiestable.apitests.reservation;

import static com.amalitech.selassiestable.apitests.support.ApiErrorSpec.apiError;
import static io.restassured.RestAssured.given;
import static io.restassured.RestAssured.withArgs;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasKey;
import static org.hamcrest.Matchers.matchesPattern;
import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.amalitech.selassiestable.apitests.support.ApiContract;
import com.amalitech.selassiestable.apitests.support.ApiParameterResolver;
import com.amalitech.selassiestable.apitests.support.BookingFixture;
import com.amalitech.selassiestable.apitests.support.FieldCase;
import com.amalitech.selassiestable.apitests.support.HttpError;
import com.amalitech.selassiestable.apitests.support.RestaurantCalendar;
import com.amalitech.selassiestable.apitests.support.SeatingAssertions;
import com.amalitech.selassiestable.apitests.support.Slot;
import com.amalitech.selassiestable.apitests.support.TableFixture;
import com.amalitech.selassiestable.apitests.support.TestData;
import com.fasterxml.jackson.core.type.TypeReference;
import io.qameta.allure.Description;
import io.qameta.allure.Feature;
import io.qameta.allure.Severity;
import io.qameta.allure.SeverityLevel;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;
import java.net.HttpURLConnection;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

@Feature("Reservations")
@ExtendWith(ApiParameterResolver.class)
class CreateReservationTest {

    private static final String LOCATION_PATTERN = ".*" + ApiContract.RESERVATIONS + "/\\d+$";
    private static final int PAST_DAYS = -1;

    private final RequestSpecification api;
    private final RestaurantCalendar calendar;
    private final TableFixture tables;
    private final BookingFixture bookings;
    private final ReservationFixture reservations;

    CreateReservationTest(RequestSpecification api, RestaurantCalendar calendar) {
        this.api = api;
        this.calendar = calendar;
        this.tables = new TableFixture(api);
        this.bookings = new BookingFixture(api, calendar);
        this.reservations = new ReservationFixture(api, calendar);
    }

    static Stream<FieldCase> validCases() {
        return TestData.read("reservations/valid-cases.json",
                new TypeReference<List<FieldCase>>() { }).stream();
    }

    static Stream<FieldCase> invalidCases() {
        return TestData.read("reservations/invalid-cases.json",
                new TypeReference<List<FieldCase>>() { }).stream();
    }

    @ParameterizedTest(name = "TC-RES-01 [{index}] Valid reservation is made: {0}")
    @MethodSource("validCases")
    @Description("A valid reservation gets 201, a Location header ending in its new id, and a "
            + "body that echoes every field sent.")
    @Severity(SeverityLevel.CRITICAL)
    void validReservation_isMade(FieldCase validCase) {
        long tableId = tables.create(ApiContract.MAX_PARTY_SIZE);
        Map<String, Object> request = validCase.applyTo(reservations.validBody(tableId));

        Response response = given()
                .spec(api)
                .body(TestData.toJson(request))
        .when()
                .post(ApiContract.RESERVATIONS)
        .then()
                .statusCode(HttpURLConnection.HTTP_CREATED)
                .contentType(ContentType.JSON)
                .header("Location", matchesPattern(LOCATION_PATTERN))
                .extract().response();

        long id = response.jsonPath().getLong("id");
        assertAll(
                () -> SeatingAssertions.assertEchoes(request, response.jsonPath()),
                () -> assertTrue(response.header("Location").endsWith("/" + id),
                        "Location ends with the new id " + id));
    }

    @Test
    @DisplayName("TC-RES-01 Location of a new reservation returns that reservation")
    @Description("Following the Location header of a 201 returns the same body as the create.")
    @Severity(SeverityLevel.NORMAL)
    void newReservationLocation_returnsTheSameReservation() {
        long tableId = tables.create(ApiContract.MAX_PARTY_SIZE);
        Response created = given()
                .spec(api)
                .body(TestData.toJson(reservations.validBody(tableId)))
                .post(ApiContract.RESERVATIONS);

        Map<String, Object> fetched = given()
                .spec(api)
        .when()
                .get(created.header("Location"))
        .then()
                .statusCode(HttpURLConnection.HTTP_OK)
                .extract().jsonPath().getMap("");

        assertEquals(created.jsonPath().getMap(""), fetched);
    }

    @ParameterizedTest(name = "TC-RES-02 [{index}] Invalid reservation is rejected: {0}")
    @MethodSource("invalidCases")
    @Description("Each invalid or missing field gets 400 VALIDATION_FAILED in the error shape, "
            + "with the field named in 'fields'.")
    @Severity(SeverityLevel.NORMAL)
    void invalidReservation_isRejectedWith400(FieldCase invalidCase) {
        long tableId = tables.create(ApiContract.MAX_PARTY_SIZE);
        Map<String, Object> request = invalidCase.applyTo(reservations.validBody(tableId));

        given()
                .spec(api)
                .body(TestData.toJson(request))
        .when()
                .post(ApiContract.RESERVATIONS)
        .then()
                .spec(apiError(HttpError.BAD_REQUEST, ApiContract.VALIDATION_FAILED))
                .body("fields", hasKey(invalidCase.field()));
    }

    @Test
    @DisplayName("TC-RES-03 Reservation for an unknown table is rejected with 404")
    @Description("A reservation naming a table that does not exist gets 404 NOT_FOUND.")
    @Severity(SeverityLevel.NORMAL)
    void reservationForUnknownTable_isRejectedWith404() {
        Map<String, Object> request = reservations.validBody(ApiContract.UNKNOWN_ID);

        given()
                .spec(api)
                .body(TestData.toJson(request))
        .when()
                .post(ApiContract.RESERVATIONS)
        .then()
                .spec(apiError(HttpError.NOT_FOUND, ApiContract.NOT_FOUND));
    }

    @Test
    @DisplayName("TC-RES-04 Reservation for a slot another reservation holds is rejected with 409")
    @Description("Double booking guard: a second reservation for the same table, date and time "
            + "gets 409 SLOT_TAKEN, and the table still holds exactly one reservation then.")
    @Severity(SeverityLevel.BLOCKER)
    void reservationForSlotHeldByReservation_isRejectedWith409() {
        long tableId = tables.create(ApiContract.MAX_PARTY_SIZE);
        Map<String, Object> first = reservations.validBody(tableId);
        reservations.create(first);
        Map<String, Object> second = reservations.validBody(tableId);
        second.put("guestName", "Another " + second.get("guestName"));

        given()
                .spec(api)
                .body(TestData.toJson(second))
        .when()
                .post(ApiContract.RESERVATIONS)
        .then()
                .spec(apiError(HttpError.CONFLICT, ApiContract.SLOT_TAKEN));

        given()
                .spec(api)
                .queryParam("date", first.get("date"))
        .when()
                .get(ApiContract.RESERVATIONS)
        .then()
                .statusCode(HttpURLConnection.HTTP_OK)
                .body("findAll { it.tableId == %d }.size()", withArgs(tableId), equalTo(1));
    }

    @Test
    @DisplayName("TC-RES-05 Reservation overlapping a booking is rejected with 409")
    @Description("The existing route respects bookings: a reservation within one seating of a "
            + "booking on the same table gets 409 SLOT_TAKEN.")
    @Severity(SeverityLevel.BLOCKER)
    void reservationOverlappingBooking_isRejectedWith409() {
        long tableId = tables.create(ApiContract.MAX_PARTY_SIZE);
        LocalTime bookedAt = reservations.seatingTime();
        bookings.book(new Slot(tableId, reservations.date(), bookedAt));
        LocalTime withinSeating = bookedAt.plus(ApiContract.SEATING.dividedBy(2));
        Map<String, Object> request = reservations.validBodyAt(tableId, withinSeating);

        given()
                .spec(api)
                .body(TestData.toJson(request))
        .when()
                .post(ApiContract.RESERVATIONS)
        .then()
                .spec(apiError(HttpError.CONFLICT, ApiContract.SLOT_TAKEN));
    }

    @Test
    @DisplayName("TC-RES-06 Reservation dated in the past is still accepted (legacy rule)")
    @Description("Documents legacy behaviour: the existing route does not check for past dates, "
            + "by design, so the current app keeps working. Bookings do check.")
    @Severity(SeverityLevel.MINOR)
    void reservationInThePast_isAccepted() {
        long tableId = tables.create(ApiContract.MAX_PARTY_SIZE);
        Map<String, Object> request = reservations.validBody(tableId);
        request.put("date", calendar.daysFromToday(PAST_DAYS).toString());

        given()
                .spec(api)
                .body(TestData.toJson(request))
        .when()
                .post(ApiContract.RESERVATIONS)
        .then()
                .statusCode(HttpURLConnection.HTTP_CREATED)
                .body("date", equalTo(request.get("date")));
    }
}

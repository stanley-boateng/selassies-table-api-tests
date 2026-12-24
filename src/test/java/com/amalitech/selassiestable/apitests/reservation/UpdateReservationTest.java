package com.amalitech.selassiestable.apitests.reservation;

import static com.amalitech.selassiestable.apitests.support.ApiErrorSpec.apiError;
import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.hasKey;
import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;

import com.amalitech.selassiestable.apitests.support.ApiContract;
import com.amalitech.selassiestable.apitests.support.ApiParameterResolver;
import com.amalitech.selassiestable.apitests.support.FieldCase;
import com.amalitech.selassiestable.apitests.support.HttpError;
import com.amalitech.selassiestable.apitests.support.RestaurantCalendar;
import com.amalitech.selassiestable.apitests.support.SeatingAssertions;
import com.amalitech.selassiestable.apitests.support.TableFixture;
import com.amalitech.selassiestable.apitests.support.TestData;
import com.fasterxml.jackson.core.type.TypeReference;
import io.qameta.allure.Description;
import io.qameta.allure.Feature;
import io.qameta.allure.Severity;
import io.qameta.allure.SeverityLevel;
import io.restassured.http.ContentType;
import io.restassured.path.json.JsonPath;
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
class UpdateReservationTest {

    private static final String ONE_RESERVATION = ApiContract.RESERVATIONS + "/{id}";

    private final RequestSpecification api;
    private final TableFixture tables;
    private final ReservationFixture reservations;

    UpdateReservationTest(RequestSpecification api, RestaurantCalendar calendar) {
        this.api = api;
        this.tables = new TableFixture(api);
        this.reservations = new ReservationFixture(api, calendar);
    }

    static Stream<FieldCase> invalidCases() {
        return TestData.read("reservations/invalid-cases.json",
                new TypeReference<List<FieldCase>>() { }).stream();
    }

    @Test
    @DisplayName("TC-RES-20 Changing a reservation saves the changes")
    @Description("PUT answers 200 with the changed reservation, and a later GET shows the "
            + "changes too.")
    @Severity(SeverityLevel.CRITICAL)
    void changedReservation_isSaved() {
        long tableId = tables.create(ApiContract.MAX_PARTY_SIZE);
        long id = reservations.create(reservations.validBody(tableId)).getLong("id");
        LocalTime later = reservations.seatingTime().plus(ApiContract.SEATING);
        Map<String, Object> change = reservations.validBodyAt(tableId, later);
        change.putAll(TestData.read("reservations/update-changes.json",
                new TypeReference<Map<String, Object>>() { }));

        JsonPath response = given()
                .spec(api)
                .body(TestData.toJson(change))
        .when()
                .put(ONE_RESERVATION, id)
        .then()
                .statusCode(HttpURLConnection.HTTP_OK)
                .contentType(ContentType.JSON)
                .extract().jsonPath();

        JsonPath fetched = given().spec(api).get(ONE_RESERVATION, id).jsonPath();
        assertAll(
                () -> SeatingAssertions.assertEchoes(change, response),
                () -> assertEquals(id, response.getLong("id"), "id is unchanged"),
                () -> assertEquals(response.getMap(""), fetched.getMap(""),
                        "GET shows the change"));
    }

    @Test
    @DisplayName("TC-RES-21 Moving a reservation within its own seating is allowed")
    @Description("A reservation does not clash with itself: moving it less than one seating "
            + "later on the same table answers 200.")
    @Severity(SeverityLevel.NORMAL)
    void moveWithinOwnSeating_isAllowed() {
        long tableId = tables.create(ApiContract.MAX_PARTY_SIZE);
        long id = reservations.create(reservations.validBody(tableId)).getLong("id");
        LocalTime slightlyLater = reservations.seatingTime().plus(ApiContract.SEATING.dividedBy(4));
        Map<String, Object> change = reservations.validBodyAt(tableId, slightlyLater);

        given()
                .spec(api)
                .body(TestData.toJson(change))
        .when()
                .put(ONE_RESERVATION, id)
        .then()
                .statusCode(HttpURLConnection.HTTP_OK);
    }

    @Test
    @DisplayName("TC-RES-22 Moving a reservation onto a taken slot is rejected with 409")
    @Description("Double booking guard on change: moving a reservation within one seating of "
            + "another on the same table gets 409 SLOT_TAKEN, and the reservation keeps its time.")
    @Severity(SeverityLevel.BLOCKER)
    void moveOntoTakenSlot_isRejectedWith409() {
        long tableId = tables.create(ApiContract.MAX_PARTY_SIZE);
        LocalTime seating = reservations.seatingTime();
        LocalTime early = seating.minus(ApiContract.SEATING);
        LocalTime late = seating.plus(ApiContract.SEATING.dividedBy(2));
        long earlyId = reservations.create(reservations.validBodyAt(tableId, early)).getLong("id");
        reservations.create(reservations.validBodyAt(tableId, late));

        given()
                .spec(api)
                .body(TestData.toJson(reservations.validBodyAt(tableId, seating)))
        .when()
                .put(ONE_RESERVATION, earlyId)
        .then()
                .spec(apiError(HttpError.CONFLICT, ApiContract.SLOT_TAKEN));

        String keptTime = given().spec(api).get(ONE_RESERVATION, earlyId).jsonPath()
                .getString("time");
        assertEquals(early, LocalTime.parse(keptTime), "the reservation keeps its time");
    }

    @ParameterizedTest(name = "TC-RES-23 [{index}] Invalid change is rejected: {0}")
    @MethodSource("invalidCases")
    @Description("Each invalid or missing field in a change gets 400 VALIDATION_FAILED, with the "
            + "field named in 'fields'.")
    @Severity(SeverityLevel.NORMAL)
    void invalidChange_isRejectedWith400(FieldCase invalidCase) {
        long tableId = tables.create(ApiContract.MAX_PARTY_SIZE);
        long id = reservations.create(reservations.validBody(tableId)).getLong("id");
        Map<String, Object> change = invalidCase.applyTo(reservations.validBody(tableId));

        given()
                .spec(api)
                .body(TestData.toJson(change))
        .when()
                .put(ONE_RESERVATION, id)
        .then()
                .spec(apiError(HttpError.BAD_REQUEST, ApiContract.VALIDATION_FAILED))
                .body("fields", hasKey(invalidCase.field()));
    }

    @Test
    @DisplayName("TC-RES-24 Changing an unknown reservation answers 404")
    @Description("A PUT to an id no reservation has gets 404 NOT_FOUND.")
    @Severity(SeverityLevel.NORMAL)
    void changeOfUnknownReservation_answers404() {
        long tableId = tables.create(ApiContract.MAX_PARTY_SIZE);

        given()
                .spec(api)
                .body(TestData.toJson(reservations.validBody(tableId)))
        .when()
                .put(ONE_RESERVATION, ApiContract.UNKNOWN_ID)
        .then()
                .spec(apiError(HttpError.NOT_FOUND, ApiContract.NOT_FOUND));
    }

    @Test
    @DisplayName("TC-RES-24 Moving a reservation to an unknown table answers 404")
    @Description("A PUT that points a reservation at a table that does not exist gets 404 "
            + "NOT_FOUND.")
    @Severity(SeverityLevel.NORMAL)
    void moveToUnknownTable_answers404() {
        long tableId = tables.create(ApiContract.MAX_PARTY_SIZE);
        long id = reservations.create(reservations.validBody(tableId)).getLong("id");

        given()
                .spec(api)
                .body(TestData.toJson(reservations.validBody(ApiContract.UNKNOWN_ID)))
        .when()
                .put(ONE_RESERVATION, id)
        .then()
                .spec(apiError(HttpError.NOT_FOUND, ApiContract.NOT_FOUND));
    }
}

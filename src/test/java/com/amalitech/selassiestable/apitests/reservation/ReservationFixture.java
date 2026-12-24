package com.amalitech.selassiestable.apitests.reservation;

import static io.restassured.RestAssured.given;

import com.amalitech.selassiestable.apitests.support.ApiContract;
import com.amalitech.selassiestable.apitests.support.RestaurantCalendar;
import com.amalitech.selassiestable.apitests.support.Slot;
import com.amalitech.selassiestable.apitests.support.TestData;
import com.fasterxml.jackson.core.type.TypeReference;
import io.qameta.allure.Step;
import io.restassured.path.json.JsonPath;
import io.restassured.specification.RequestSpecification;
import java.net.HttpURLConnection;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.LinkedHashMap;
import java.util.Map;

/** Builds valid reservation bodies from test data, and makes reservations as preconditions. */
public class ReservationFixture {

    private static final String BASE_RESERVATION = "reservations/base-reservation.json";

    private final RequestSpecification api;
    private final RestaurantCalendar calendar;
    private final ReservationTemplate template;

    /** Creates the fixture for the API behind the given spec, dating bodies by the calendar. */
    public ReservationFixture(RequestSpecification api, RestaurantCalendar calendar) {
        this.api = api;
        this.calendar = calendar;
        this.template = TestData.read(BASE_RESERVATION, new TypeReference<>() { });
    }

    /** A valid body for the table, on the template's date and at its time. */
    Map<String, Object> validBody(long tableId) {
        return validBodyAt(tableId, seatingTime());
    }

    /** A valid body for the table, on the template's date at the given time. */
    Map<String, Object> validBodyAt(long tableId, LocalTime time) {
        return validBodyFor(new Slot(tableId, date(), time));
    }

    /** A valid body for the given slot, with the template's party and guest. */
    public Map<String, Object> validBodyFor(Slot slot) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("tableId", slot.tableId());
        body.put("date", slot.date().toString());
        body.put("time", slot.time().toString());
        body.put("partySize", template.body().partySize());
        body.put("guestName", template.body().guestName());
        body.put("phone", template.body().phone());
        return body;
    }

    /** The date every valid body uses. */
    LocalDate date() {
        return calendar.daysFromToday(template.fixture().daysAhead());
    }

    /** The time every valid body uses unless a test picks another. */
    LocalTime seatingTime() {
        return LocalTime.parse(template.body().time());
    }

    /** Makes the reservation and returns the API's response body. */
    @Step("Precondition: make a reservation")
    public JsonPath create(Map<String, Object> body) {
        return given()
                .spec(api)
                .body(TestData.toJson(body))
                .post(ApiContract.RESERVATIONS)
                .then()
                .statusCode(HttpURLConnection.HTTP_CREATED)
                .extract().jsonPath();
    }

    /** base-reservation.json: the request fields, apart from the settings only the fixture uses. */
    private record ReservationTemplate(BodyFields body, FixtureSettings fixture) {
    }

    private record BodyFields(String time, int partySize, String guestName, String phone) {
    }

    private record FixtureSettings(int daysAhead) {
    }
}

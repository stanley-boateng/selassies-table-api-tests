package com.amalitech.selassiestable.apitests.support;

import static io.restassured.RestAssured.given;

import com.fasterxml.jackson.core.type.TypeReference;
import io.qameta.allure.Step;
import io.restassured.path.json.JsonPath;
import io.restassured.specification.RequestSpecification;
import java.net.HttpURLConnection;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Builds valid booking bodies from test data, and books, reads, lists and cancels bookings as
 * preconditions and follow-up checks. Each call checks its own status, so a broken precondition
 * fails with a clear message instead of a null further on.
 */
public class BookingFixture {

    private static final String BASE_BOOKING = "bookings/base-booking.json";

    private final RequestSpecification api;
    private final RestaurantCalendar calendar;
    private final BookingTemplate template;

    /** Creates the fixture for the API behind the given spec, dating bodies by the calendar. */
    public BookingFixture(RequestSpecification api, RestaurantCalendar calendar) {
        this.api = api;
        this.calendar = calendar;
        this.template = TestData.read(BASE_BOOKING, new TypeReference<>() { });
    }

    /** A fresh idempotency key, so a request is a new attempt and not a retry. */
    public String newKey() {
        return UUID.randomUUID().toString();
    }

    /** The template's date and time on the given table. */
    public Slot slot(long tableId) {
        return new Slot(tableId, calendar.daysFromToday(template.fixture().daysAhead()),
                LocalTime.parse(template.body().time()));
    }

    /** A date within the booking window that no test books, so its list is empty. */
    public LocalDate quietDate() {
        return calendar.daysFromToday(template.fixture().quietDaysAhead());
    }

    /** The party size every valid body uses. */
    public int partySize() {
        return template.body().partySize();
    }

    /** A valid body for the slot, with the template's party and guest. */
    public Map<String, Object> validBody(Slot slot) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("tableId", slot.tableId());
        body.put("date", slot.date().toString());
        body.put("time", slot.time().toString());
        body.put("partySize", template.body().partySize());
        body.put("guestName", template.body().guestName());
        body.put("phone", template.body().phone());
        return body;
    }

    /** A valid body for the slot under a second guest's name, as a different party would send. */
    public Map<String, Object> validBodyForSecondGuest(Slot slot) {
        Map<String, Object> body = validBody(slot);
        body.put("guestName", template.fixture().secondGuestName());
        return body;
    }

    /** Books the slot with a new key and returns the booking. */
    public JsonPath book(Slot slot) {
        return book(newKey(), validBody(slot));
    }

    /** Books with the given key and body and returns the booking. */
    @Step("Precondition: book with key {key}")
    public JsonPath book(String key, Map<String, Object> body) {
        return given().spec(api).header(ApiContract.IDEMPOTENCY_KEY, key)
                .body(TestData.toJson(body))
                .post(ApiContract.BOOKINGS)
                .then().statusCode(HttpURLConnection.HTTP_CREATED)
                .extract().jsonPath();
    }

    /** Reads the booking, expecting it to exist and not be cancelled. */
    @Step("Read booking {id}")
    public JsonPath fetch(long id) {
        return given().spec(api).get(ApiContract.BOOKING_BY_ID, id)
                .then().statusCode(HttpURLConnection.HTTP_OK)
                .extract().jsonPath();
    }

    /** The confirmed bookings of the date, as the list route returns them. */
    @Step("List bookings on {date}")
    public JsonPath listOn(LocalDate date) {
        return given().spec(api).queryParam("date", date.toString()).get(ApiContract.BOOKINGS)
                .then().statusCode(HttpURLConnection.HTTP_OK)
                .extract().jsonPath();
    }

    /** How many confirmed bookings the slot's table has on the slot's date. */
    public int countOnTable(Slot slot) {
        return listOn(slot.date()).param("tableId", slot.tableId())
                .getList("findAll { it.tableId == tableId }").size();
    }

    /** Cancels the booking. */
    @Step("Precondition: cancel booking {id}")
    public void cancel(long id) {
        given().spec(api).delete(ApiContract.BOOKING_BY_ID, id)
                .then().statusCode(HttpURLConnection.HTTP_NO_CONTENT);
    }

    /** base-booking.json: the request fields, apart from the settings only the fixture uses. */
    private record BookingTemplate(BodyFields body, FixtureSettings fixture) {
    }

    private record BodyFields(String time, int partySize, String guestName, String phone) {
    }

    private record FixtureSettings(int daysAhead, int quietDaysAhead, String secondGuestName) {
    }
}

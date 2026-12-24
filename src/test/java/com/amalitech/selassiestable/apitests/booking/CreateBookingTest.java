package com.amalitech.selassiestable.apitests.booking;

import static com.amalitech.selassiestable.apitests.support.ApiErrorSpec.apiError;
import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.nullValue;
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
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

@Feature("Bookings")
@ExtendWith(ApiParameterResolver.class)
class CreateBookingTest {

    private static final String CONFIRMED = "CONFIRMED";

    private final RequestSpecification api;
    private final TableFixture tables;
    private final BookingFixture bookings;

    CreateBookingTest(RequestSpecification api, RestaurantCalendar calendar) {
        this.api = api;
        this.tables = new TableFixture(api);
        this.bookings = new BookingFixture(api, calendar);
    }

    static Stream<FieldCase> validCases() {
        return TestData.read("bookings/valid-cases.json",
                new TypeReference<List<FieldCase>>() { }).stream();
    }

    @Test
    @DisplayName("TC-BKG-01 A booking for a free table is confirmed")
    @Description("POST answers 201 with a Location ending in the new id, no replay header, "
            + "status CONFIRMED, and every field that was sent.")
    @Severity(SeverityLevel.BLOCKER)
    void bookingForFreeTable_isConfirmed() {
        Slot slot = bookings.slot(tables.create(ApiContract.MAX_PARTY_SIZE));
        Map<String, Object> request = bookings.validBody(slot);

        Response response = postBooking(request)
        .then()
                .statusCode(HttpURLConnection.HTTP_CREATED)
                .contentType(ContentType.JSON)
                .header(ApiContract.IDEMPOTENT_REPLAYED, nullValue())
                .body("status", equalTo(CONFIRMED))
                .extract().response();

        String location = response.header(ApiContract.LOCATION);
        long id = response.jsonPath().getLong("id");
        assertAll(
                () -> SeatingAssertions.assertEchoes(request, response.jsonPath()),
                () -> assertTrue(location.endsWith(ApiContract.BOOKINGS + "/" + id),
                        "Location " + location + " points at booking " + id));
    }

    @Test
    @DisplayName("TC-BKG-01 The Location of a new booking returns that booking")
    @Description("Following the Location header of a 201 returns the same booking body.")
    @Severity(SeverityLevel.CRITICAL)
    void newBookingLocation_returnsTheSameBooking() {
        Slot slot = bookings.slot(tables.create(ApiContract.MAX_PARTY_SIZE));
        Response created = postBooking(bookings.validBody(slot))
                .then().statusCode(HttpURLConnection.HTTP_CREATED).extract().response();

        Response fetched = given().spec(api).get(created.header(ApiContract.LOCATION));

        assertAll(
                () -> assertEquals(HttpURLConnection.HTTP_OK, fetched.statusCode(), "status"),
                () -> assertEquals(created.jsonPath().getMap(""), fetched.jsonPath().getMap(""),
                        "body"));
    }

    @ParameterizedTest(name = "TC-BKG-02 [{index}] Booking at a field limit is confirmed: {0}")
    @MethodSource("validCases")
    @Description("Each valid boundary value (party of 1 and 20, a 100-character name, a phone "
            + "of 7 or 15 digits or with a country code) answers 201 and is echoed back.")
    @Severity(SeverityLevel.NORMAL)
    void bookingAtFieldLimit_isConfirmed(FieldCase validCase) {
        Slot slot = bookings.slot(tables.create(ApiContract.MAX_PARTY_SIZE));
        Map<String, Object> request = validCase.applyTo(bookings.validBody(slot));

        Response response = postBooking(request)
        .then()
                .statusCode(HttpURLConnection.HTTP_CREATED)
                .extract().response();

        SeatingAssertions.assertEchoes(request, response.jsonPath());
    }

    @Test
    @DisplayName("TC-BKG-04 A party that exactly fills the table is confirmed")
    @Description("A table with as many seats as the party answers 201.")
    @Severity(SeverityLevel.NORMAL)
    void partyFillingTheTable_isConfirmed() {
        Slot slot = bookings.slot(tables.create(bookings.partySize()));

        postBooking(bookings.validBody(slot))
        .then()
                .statusCode(HttpURLConnection.HTTP_CREATED);
    }

    @Test
    @DisplayName("TC-BKG-04 A party larger than the table is rejected with 422")
    @Description("A party one larger than the table's seats gets 422 PARTY_TOO_LARGE.")
    @Severity(SeverityLevel.CRITICAL)
    void partyLargerThanTable_isRejectedWith422() {
        Slot slot = bookings.slot(tables.create(bookings.partySize()));
        Map<String, Object> request = bookings.validBody(slot);
        request.put("partySize", bookings.partySize() + 1);

        postBooking(request)
        .then()
                .spec(apiError(HttpError.UNPROCESSABLE_CONTENT, ApiContract.PARTY_TOO_LARGE));
    }

    @Test
    @DisplayName("TC-BKG-15 A booking for an unknown table answers 404")
    @Description("A booking for a table id that does not exist gets 404 NOT_FOUND.")
    @Severity(SeverityLevel.NORMAL)
    void bookingForUnknownTable_answers404() {
        Slot slot = bookings.slot(ApiContract.UNKNOWN_ID);

        postBooking(bookings.validBody(slot))
        .then()
                .spec(apiError(HttpError.NOT_FOUND, ApiContract.NOT_FOUND));
    }

    private Response postBooking(Map<String, Object> body) {
        return given()
                .spec(api)
                .header(ApiContract.IDEMPOTENCY_KEY, bookings.newKey())
                .body(TestData.toJson(body))
        .when()
                .post(ApiContract.BOOKINGS);
    }
}

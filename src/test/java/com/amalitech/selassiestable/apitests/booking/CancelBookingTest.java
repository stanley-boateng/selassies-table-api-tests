package com.amalitech.selassiestable.apitests.booking;

import static com.amalitech.selassiestable.apitests.support.ApiErrorSpec.apiError;
import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.emptyString;
import static org.junit.jupiter.api.Assertions.assertEquals;

import com.amalitech.selassiestable.apitests.support.ApiContract;
import com.amalitech.selassiestable.apitests.support.ApiParameterResolver;
import com.amalitech.selassiestable.apitests.support.BookingFixture;
import com.amalitech.selassiestable.apitests.support.HttpError;
import com.amalitech.selassiestable.apitests.support.RestaurantCalendar;
import com.amalitech.selassiestable.apitests.support.Slot;
import com.amalitech.selassiestable.apitests.support.TableFixture;
import com.amalitech.selassiestable.apitests.support.TestData;
import io.qameta.allure.Description;
import io.qameta.allure.Feature;
import io.qameta.allure.Severity;
import io.qameta.allure.SeverityLevel;
import io.restassured.specification.RequestSpecification;
import java.net.HttpURLConnection;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@Feature("Bookings")
@ExtendWith(ApiParameterResolver.class)
class CancelBookingTest {

    private static final String CANCELLED_EVENTS = "findAll { it.type == 'CANCELLED' }.size()";

    private final RequestSpecification api;
    private final TableFixture tables;
    private final BookingFixture bookings;

    CancelBookingTest(RequestSpecification api, RestaurantCalendar calendar) {
        this.api = api;
        this.tables = new TableFixture(api);
        this.bookings = new BookingFixture(api, calendar);
    }

    @Test
    @DisplayName("TC-BKG-35 A cancelled booking answers 410 when read")
    @Description("DELETE answers 204 with no body; reading the booking afterwards gets "
            + "410 BOOKING_CANCELLED.")
    @Severity(SeverityLevel.CRITICAL)
    void cancelledBooking_answers410OnRead() {
        long id = bookings.book(bookings.slot(tables.create(ApiContract.MAX_PARTY_SIZE)))
                .getLong("id");

        given()
                .spec(api)
        .when()
                .delete(ApiContract.BOOKING_BY_ID, id)
        .then()
                .statusCode(HttpURLConnection.HTTP_NO_CONTENT)
                .body(emptyString());

        given()
                .spec(api)
        .when()
                .get(ApiContract.BOOKING_BY_ID, id)
        .then()
                .spec(apiError(HttpError.GONE, ApiContract.BOOKING_CANCELLED));
    }

    @Test
    @DisplayName("TC-BKG-35 A cancelled booking leaves the date's list")
    @Description("After DELETE, the list for the booking's date no longer holds it.")
    @Severity(SeverityLevel.NORMAL)
    void cancelledBooking_leavesTheDateList() {
        Slot slot = bookings.slot(tables.create(ApiContract.MAX_PARTY_SIZE));
        long id = bookings.book(slot).getLong("id");

        given()
                .spec(api)
        .when()
                .delete(ApiContract.BOOKING_BY_ID, id)
        .then()
                .statusCode(HttpURLConnection.HTTP_NO_CONTENT);

        assertEquals(0, bookings.countOnTable(slot), "bookings on the table");
    }

    @Test
    @DisplayName("TC-BKG-36 Cancelling twice answers 204 and records one cancellation")
    @Description("Cancel is safe to repeat: a second DELETE answers 204 again, and the "
            + "history still holds a single CANCELLED event.")
    @Severity(SeverityLevel.NORMAL)
    void secondCancel_answers204_andRecordsOneCancellation() {
        long id = bookings.book(bookings.slot(tables.create(ApiContract.MAX_PARTY_SIZE)))
                .getLong("id");
        bookings.cancel(id);

        given()
                .spec(api)
        .when()
                .delete(ApiContract.BOOKING_BY_ID, id)
        .then()
                .statusCode(HttpURLConnection.HTTP_NO_CONTENT);

        int cancellations = given().spec(api).get(ApiContract.BOOKING_HISTORY, id)
                .then().statusCode(HttpURLConnection.HTTP_OK)
                .extract().jsonPath().getInt(CANCELLED_EVENTS);
        assertEquals(1, cancellations, "CANCELLED events in the history");
    }

    @Test
    @DisplayName("TC-BKG-37 Cancelling a booking frees its slot")
    @Description("Once a booking is cancelled, a new booking for the same table, date and "
            + "time answers 201.")
    @Severity(SeverityLevel.CRITICAL)
    void cancelledBookingsSlot_canBeBookedAgain() {
        Slot slot = bookings.slot(tables.create(ApiContract.MAX_PARTY_SIZE));
        bookings.cancel(bookings.book(slot).getLong("id"));

        given()
                .spec(api)
                .header(ApiContract.IDEMPOTENCY_KEY, bookings.newKey())
                .body(TestData.toJson(bookings.validBodyForSecondGuest(slot)))
        .when()
                .post(ApiContract.BOOKINGS)
        .then()
                .statusCode(HttpURLConnection.HTTP_CREATED);
    }

    @Test
    @DisplayName("TC-BKG-38 Cancelling an unknown booking answers 404")
    @Description("DELETE of an id no booking has gets 404 NOT_FOUND.")
    @Severity(SeverityLevel.NORMAL)
    void cancelOfUnknownBooking_answers404() {
        given()
                .spec(api)
        .when()
                .delete(ApiContract.BOOKING_BY_ID, ApiContract.UNKNOWN_ID)
        .then()
                .spec(apiError(HttpError.NOT_FOUND, ApiContract.NOT_FOUND));
    }
}

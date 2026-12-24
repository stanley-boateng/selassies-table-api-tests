package com.amalitech.selassiestable.apitests.booking;

import static com.amalitech.selassiestable.apitests.support.ApiErrorSpec.apiError;
import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.contains;
import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;

import com.amalitech.selassiestable.apitests.support.ApiContract;
import com.amalitech.selassiestable.apitests.support.ApiParameterResolver;
import com.amalitech.selassiestable.apitests.support.BookingFixture;
import com.amalitech.selassiestable.apitests.support.HttpError;
import com.amalitech.selassiestable.apitests.support.RestaurantCalendar;
import com.amalitech.selassiestable.apitests.support.TableFixture;
import io.qameta.allure.Description;
import io.qameta.allure.Feature;
import io.qameta.allure.Severity;
import io.qameta.allure.SeverityLevel;
import io.restassured.specification.RequestSpecification;
import java.net.HttpURLConnection;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@Feature("Bookings")
@ExtendWith(ApiParameterResolver.class)
class BookingHistoryTest {

    private final RequestSpecification api;
    private final TableFixture tables;
    private final BookingFixture bookings;

    BookingHistoryTest(RequestSpecification api, RestaurantCalendar calendar) {
        this.api = api;
        this.tables = new TableFixture(api);
        this.bookings = new BookingFixture(api, calendar);
    }

    @Test
    @DisplayName("TC-BKG-39 A booking's history records its creation and cancellation")
    @Description("History answers 200 with a CREATED then a CANCELLED event, each with an "
            + "ISO-8601 instant and a snapshot of the booking as it was: CONFIRMED, then "
            + "CANCELLED.")
    @Severity(SeverityLevel.NORMAL)
    void historyOfCancelledBooking_recordsCreationThenCancellation() {
        long id = bookings.book(bookings.slot(tables.create(ApiContract.MAX_PARTY_SIZE)))
                .getLong("id");
        bookings.cancel(id);

        List<String> times = given()
                .spec(api)
        .when()
                .get(ApiContract.BOOKING_HISTORY, id)
        .then()
                .statusCode(HttpURLConnection.HTTP_OK)
                .body("type", contains("CREATED", "CANCELLED"))
                .body("booking.status", contains("CONFIRMED", "CANCELLED"))
                .extract().jsonPath().getList("at", String.class);

        assertAll("event times are ISO-8601 instants", times.stream()
                .map(at -> () -> assertDoesNotThrow(() -> Instant.parse(at), at)));
    }

    @Test
    @DisplayName("TC-BKG-40 The history of an unknown booking answers 404")
    @Description("History of an id no booking has gets 404 NOT_FOUND.")
    @Severity(SeverityLevel.NORMAL)
    void historyOfUnknownBooking_answers404() {
        given()
                .spec(api)
        .when()
                .get(ApiContract.BOOKING_HISTORY, ApiContract.UNKNOWN_ID)
        .then()
                .spec(apiError(HttpError.NOT_FOUND, ApiContract.NOT_FOUND));
    }
}

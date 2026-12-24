package com.amalitech.selassiestable.apitests.booking;

import static com.amalitech.selassiestable.apitests.support.ApiErrorSpec.apiError;
import static io.restassured.RestAssured.given;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.containsInRelativeOrder;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasKey;

import com.amalitech.selassiestable.apitests.support.ApiContract;
import com.amalitech.selassiestable.apitests.support.ApiParameterResolver;
import com.amalitech.selassiestable.apitests.support.BookingFixture;
import com.amalitech.selassiestable.apitests.support.HttpError;
import com.amalitech.selassiestable.apitests.support.RestaurantCalendar;
import com.amalitech.selassiestable.apitests.support.Slot;
import com.amalitech.selassiestable.apitests.support.TableFixture;
import io.qameta.allure.Description;
import io.qameta.allure.Feature;
import io.qameta.allure.Severity;
import io.qameta.allure.SeverityLevel;
import io.restassured.specification.RequestSpecification;
import java.net.HttpURLConnection;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvFileSource;

@Feature("Bookings")
@ExtendWith(ApiParameterResolver.class)
class ListBookingsTest {

    private static final String CONFIRMED = "CONFIRMED";
    private static final String DATE = "date";

    private final RequestSpecification api;
    private final TableFixture tables;
    private final BookingFixture bookings;

    ListBookingsTest(RequestSpecification api, RestaurantCalendar calendar) {
        this.api = api;
        this.tables = new TableFixture(api);
        this.bookings = new BookingFixture(api, calendar);
    }

    @Test
    @DisplayName("TC-BKG-32 Bookings of a date are listed earliest seating first")
    @Description("A later booking made first and an earlier one made second come back in "
            + "seating order, not in the order they were made.")
    @Severity(SeverityLevel.NORMAL)
    void bookingsOfDate_areListedEarliestFirst() {
        Slot slot = bookings.slot(tables.create(ApiContract.MAX_PARTY_SIZE));
        long lateId = bookings.book(slot.at(slot.time().plus(ApiContract.SEATING))).getLong("id");
        long earlyId = bookings.book(slot.at(slot.time().minus(ApiContract.SEATING.dividedBy(2))))
                .getLong("id");

        List<Long> ids = given()
                .spec(api)
                .queryParam(DATE, slot.date().toString())
        .when()
                .get(ApiContract.BOOKINGS)
        .then()
                .statusCode(HttpURLConnection.HTTP_OK)
                .extract().jsonPath().getList("id", Long.class);

        assertThat(ids, containsInRelativeOrder(earlyId, lateId));
    }

    @Test
    @DisplayName("TC-BKG-32 A date's list holds only confirmed bookings of that date")
    @Description("Every entry in the list for a date has that date and status CONFIRMED, and "
            + "a new booking for the date is among them.")
    @Severity(SeverityLevel.NORMAL)
    void listOfDate_holdsOnlyConfirmedBookingsOfThatDate() {
        Slot slot = bookings.slot(tables.create(ApiContract.MAX_PARTY_SIZE));
        long id = bookings.book(slot).getLong("id");

        given()
                .spec(api)
                .queryParam(DATE, slot.date().toString())
        .when()
                .get(ApiContract.BOOKINGS)
        .then()
                .statusCode(HttpURLConnection.HTTP_OK)
                .body("id", hasItem(Math.toIntExact(id)))
                .body(DATE, everyItem(equalTo(slot.date().toString())))
                .body("status", everyItem(equalTo(CONFIRMED)));
    }

    @Test
    @DisplayName("TC-BKG-33 A date with no bookings lists nothing")
    @Description("The list for a date no test books answers 200 with an empty array.")
    @Severity(SeverityLevel.MINOR)
    void dateWithoutBookings_listsNothing() {
        given()
                .spec(api)
                .queryParam(DATE, bookings.quietDate().toString())
        .when()
                .get(ApiContract.BOOKINGS)
        .then()
                .statusCode(HttpURLConnection.HTTP_OK)
                .body("$", empty());
    }

    @Test
    @DisplayName("TC-BKG-34 Listing without a date is rejected with 400")
    @Description("The date parameter is required: leaving it out gets 400 VALIDATION_FAILED.")
    @Severity(SeverityLevel.NORMAL)
    void listWithoutDate_isRejectedWith400() {
        given()
                .spec(api)
        .when()
                .get(ApiContract.BOOKINGS)
        .then()
                .spec(apiError(HttpError.BAD_REQUEST, ApiContract.VALIDATION_FAILED));
    }

    @ParameterizedTest(name = "TC-BKG-34 [{index}] Malformed date filter is rejected: {0}")
    @CsvFileSource(resources = "/testdata/invalid-date-filters.csv", numLinesToSkip = 1)
    @Description("A date that is not yyyy-MM-dd gets 400 VALIDATION_FAILED with 'fields.date'.")
    @Severity(SeverityLevel.NORMAL)
    void malformedDateFilter_isRejectedWith400(String description, String date) {
        given()
                .spec(api)
                .queryParam(DATE, date)
        .when()
                .get(ApiContract.BOOKINGS)
        .then()
                .spec(apiError(HttpError.BAD_REQUEST, ApiContract.VALIDATION_FAILED))
                .body("fields", hasKey(DATE));
    }
}

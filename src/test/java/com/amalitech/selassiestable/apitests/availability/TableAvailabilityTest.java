package com.amalitech.selassiestable.apitests.availability;

import static com.amalitech.selassiestable.apitests.support.ApiErrorSpec.apiError;
import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasItems;
import static org.hamcrest.Matchers.hasKey;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;

import com.amalitech.selassiestable.apitests.support.ApiContract;
import com.amalitech.selassiestable.apitests.support.ApiParameterResolver;
import com.amalitech.selassiestable.apitests.support.BookingFixture;
import com.amalitech.selassiestable.apitests.support.FieldCase;
import com.amalitech.selassiestable.apitests.support.HttpError;
import com.amalitech.selassiestable.apitests.support.RestaurantCalendar;
import com.amalitech.selassiestable.apitests.support.Slot;
import com.amalitech.selassiestable.apitests.support.TableFixture;
import com.amalitech.selassiestable.apitests.support.TestData;
import com.fasterxml.jackson.core.type.TypeReference;
import io.qameta.allure.Description;
import io.qameta.allure.Feature;
import io.qameta.allure.Severity;
import io.qameta.allure.SeverityLevel;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;
import java.net.HttpURLConnection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

@Feature("Availability")
@ExtendWith(ApiParameterResolver.class)
class TableAvailabilityTest {

    private static final int YESTERDAY = -1;

    private final RequestSpecification api;
    private final RestaurantCalendar calendar;
    private final TableFixture tables;
    private final BookingFixture bookings;

    TableAvailabilityTest(RequestSpecification api, RestaurantCalendar calendar) {
        this.api = api;
        this.calendar = calendar;
        this.tables = new TableFixture(api);
        this.bookings = new BookingFixture(api, calendar);
    }

    static Stream<FieldCase> invalidQueries() {
        return TestData.read("availability/invalid-queries.json",
                new TypeReference<List<FieldCase>>() { }).stream();
    }

    static Stream<Integer> daysOutsideBookingWindow() {
        return Stream.of(YESTERDAY, ApiContract.BOOKING_HORIZON_DAYS + 1);
    }

    @Test
    @DisplayName("TC-AVL-01 Free tables that seat the party are offered, smallest first")
    @Description("A table that exactly seats the party and a larger one, both free, are both "
            + "offered, and the whole list is ordered by seats, smallest first.")
    @Severity(SeverityLevel.CRITICAL)
    void freeTables_areOfferedSmallestFirst() {
        long exactFit = tables.create(bookings.partySize());
        long larger = tables.create(ApiContract.MAX_PARTY_SIZE);
        Slot slot = bookings.slot(exactFit);

        Response response = findFreeTables(slot, bookings.partySize())
        .then()
                .statusCode(HttpURLConnection.HTTP_OK)
                .body("id", hasItems(Math.toIntExact(exactFit), Math.toIntExact(larger)))
                .extract().response();

        List<Integer> seats = response.jsonPath().getList("seats", Integer.class);
        assertEquals(seats.stream().sorted().toList(), seats, "seats in ascending order");
    }

    @Test
    @DisplayName("TC-AVL-02 A table booked within the seating is not offered")
    @Description("A table booked at the template time is left out for a lookup a quarter of "
            + "a seating later on the same date.")
    @Severity(SeverityLevel.CRITICAL)
    void bookedTable_isNotOffered() {
        Slot booked = bookings.slot(tables.create(ApiContract.MAX_PARTY_SIZE));
        bookings.book(booked);
        Slot lookup = booked.at(booked.time().plus(ApiContract.SEATING.dividedBy(4)));

        findFreeTables(lookup, bookings.partySize())
        .then()
                .statusCode(HttpURLConnection.HTTP_OK)
                .body("id", not(hasItem(Math.toIntExact(booked.tableId()))));
    }

    @Test
    @DisplayName("TC-AVL-03 Only tables that seat the whole party are offered")
    @Description("For the largest party, a free table one seat short is left out, a free table "
            + "of the right size is offered, and every offered table seats the party.")
    @Severity(SeverityLevel.NORMAL)
    void tooSmallTable_isNotOffered() {
        int party = ApiContract.MAX_PARTY_SIZE;
        long oneSeatShort = tables.create(party - 1);
        long fits = tables.create(party);
        Slot slot = bookings.slot(fits);

        findFreeTables(slot, party)
        .then()
                .statusCode(HttpURLConnection.HTTP_OK)
                .body("id", hasItem(Math.toIntExact(fits)))
                .body("id", not(hasItem(Math.toIntExact(oneSeatShort))))
                .body("seats", everyItem(greaterThanOrEqualTo(party)));
    }

    @ParameterizedTest(name = "TC-AVL-04 [{index}] Invalid lookup is rejected: {0}")
    @MethodSource("invalidQueries")
    @Description("Each missing or invalid parameter gets 400 VALIDATION_FAILED with the "
            + "parameter named in 'fields'.")
    @Severity(SeverityLevel.NORMAL)
    void invalidLookup_isRejectedWith400(FieldCase invalidCase) {
        Slot slot = bookings.slot(ApiContract.UNKNOWN_ID);
        Map<String, Object> query = invalidCase.applyTo(validQuery(slot, bookings.partySize()));

        given()
                .spec(api)
                .queryParams(query)
        .when()
                .get(ApiContract.AVAILABILITY)
        .then()
                .spec(apiError(HttpError.BAD_REQUEST, ApiContract.VALIDATION_FAILED))
                .body("fields", hasKey(invalidCase.field()));
    }

    @ParameterizedTest(name = "TC-AVL-04 [{index}] Lookup {0} days from today is rejected")
    @MethodSource("daysOutsideBookingWindow")
    @Description("A date in the past or after the booking horizon gets 400 with "
            + "'fields.date'.")
    @Severity(SeverityLevel.NORMAL)
    void lookupOutsideDateWindow_isRejectedWith400(int daysFromToday) {
        Slot slot = new Slot(ApiContract.UNKNOWN_ID, calendar.daysFromToday(daysFromToday),
                bookings.slot(ApiContract.UNKNOWN_ID).time());

        findFreeTables(slot, bookings.partySize())
        .then()
                .spec(apiError(HttpError.BAD_REQUEST, ApiContract.VALIDATION_FAILED))
                .body("fields", hasKey("date"));
    }

    @Test
    @DisplayName("TC-AVL-04 A lookup after the last seating is rejected")
    @Description("A time one minute after the last seating gets 400 with 'fields.time'.")
    @Severity(SeverityLevel.NORMAL)
    void lookupAfterLastSeating_isRejectedWith400() {
        Slot slot = bookings.slot(ApiContract.UNKNOWN_ID)
                .at(ApiContract.LAST_SEATING.plusMinutes(1));

        findFreeTables(slot, bookings.partySize())
        .then()
                .spec(apiError(HttpError.BAD_REQUEST, ApiContract.VALIDATION_FAILED))
                .body("fields", hasKey("time"));
    }

    private Response findFreeTables(Slot slot, int partySize) {
        return given()
                .spec(api)
                .queryParams(validQuery(slot, partySize))
        .when()
                .get(ApiContract.AVAILABILITY);
    }

    private static Map<String, Object> validQuery(Slot slot, int partySize) {
        Map<String, Object> query = new LinkedHashMap<>();
        query.put("date", slot.date().toString());
        query.put("time", slot.time().toString());
        query.put("partySize", partySize);
        return query;
    }
}

package com.amalitech.selassiestable.apitests.booking;

import static com.amalitech.selassiestable.apitests.support.ApiErrorSpec.apiError;
import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;

import com.amalitech.selassiestable.apitests.reservation.ReservationFixture;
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
import io.restassured.path.json.JsonPath;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;
import java.net.HttpURLConnection;
import java.time.Duration;
import java.time.LocalTime;
import java.util.Map;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

@Feature("Bookings")
@ExtendWith(ApiParameterResolver.class)
class CreateBookingConflictTest {

    private static final Duration ONE_MINUTE = Duration.ofMinutes(1);

    private final RequestSpecification api;
    private final TableFixture tables;
    private final BookingFixture bookings;
    private final ReservationFixture reservations;

    CreateBookingConflictTest(RequestSpecification api, RestaurantCalendar calendar) {
        this.api = api;
        this.tables = new TableFixture(api);
        this.bookings = new BookingFixture(api, calendar);
        this.reservations = new ReservationFixture(api, calendar);
    }

    static Stream<Duration> offsetsClearOfTheSeating() {
        return Stream.of(ApiContract.SEATING.negated(), ApiContract.SEATING);
    }

    static Stream<Duration> offsetsInsideTheSeating() {
        return Stream.of(ApiContract.SEATING.negated().plus(ONE_MINUTE),
                ApiContract.SEATING.minus(ONE_MINUTE));
    }

    @Test
    @DisplayName("TC-BKG-20 A booking for a taken slot is rejected with 409 SLOT_TAKEN")
    @Description("Double booking guard: a second party booking the same table, date and time "
            + "with its own key gets 409 SLOT_TAKEN naming the table, time and date; the first "
            + "booking is unchanged and stays the only one on the table.")
    @Severity(SeverityLevel.BLOCKER)
    void bookingOverlappingSlot_isRejectedWith409SlotTaken() {
        Slot slot = bookings.slot(tables.create(ApiContract.MAX_PARTY_SIZE));
        JsonPath first = bookings.book(slot);

        given()
                .spec(api)
                .header(ApiContract.IDEMPOTENCY_KEY, bookings.newKey())
                .body(TestData.toJson(bookings.validBodyForSecondGuest(slot)))
        .when()
                .post(ApiContract.BOOKINGS)
        .then()
                .spec(apiError(HttpError.CONFLICT, ApiContract.SLOT_TAKEN))
                .body("message", allOf(containsString(String.valueOf(slot.tableId())),
                        containsString(slot.time().toString()),
                        containsString(slot.date().toString())));

        JsonPath firstNow = bookings.fetch(first.getLong("id"));
        assertAll(
                () -> assertEquals(first.getMap(""), firstNow.getMap(""), "first booking"),
                () -> assertEquals(1, bookings.countOnTable(slot), "bookings on the table"));
    }

    @ParameterizedTest(name = "TC-BKG-21 [{index}] Booking {0} from a booked seating is accepted")
    @MethodSource("offsetsClearOfTheSeating")
    @Description("Clash window boundary: a booking exactly one seating before or after another "
            + "on the same table does not overlap it and answers 201.")
    @Severity(SeverityLevel.CRITICAL)
    void bookingOneSeatingAway_isAccepted(Duration offset) {
        Slot booked = bookings.slot(tables.create(ApiContract.MAX_PARTY_SIZE));
        bookings.book(booked);
        Slot neighbour = booked.at(booked.time().plus(offset));

        postBooking(bookings.validBodyForSecondGuest(neighbour))
        .then()
                .statusCode(HttpURLConnection.HTTP_CREATED);
    }

    @ParameterizedTest(name = "TC-BKG-21 [{index}] Booking {0} from a booked seating is rejected")
    @MethodSource("offsetsInsideTheSeating")
    @Description("Clash window boundary: a booking one minute inside another's seating on the "
            + "same table gets 409 SLOT_TAKEN.")
    @Severity(SeverityLevel.CRITICAL)
    void bookingJustInsideSeating_isRejectedWith409(Duration offset) {
        Slot booked = bookings.slot(tables.create(ApiContract.MAX_PARTY_SIZE));
        bookings.book(booked);
        Slot neighbour = booked.at(booked.time().plus(offset));

        postBooking(bookings.validBodyForSecondGuest(neighbour))
        .then()
                .spec(apiError(HttpError.CONFLICT, ApiContract.SLOT_TAKEN));
    }

    @Test
    @DisplayName("TC-BKG-22 The same time on another table is accepted")
    @Description("A clash is per table: booking a second table at the time the first is "
            + "booked answers 201.")
    @Severity(SeverityLevel.NORMAL)
    void sameTimeOnAnotherTable_isAccepted() {
        Slot booked = bookings.slot(tables.create(ApiContract.MAX_PARTY_SIZE));
        bookings.book(booked);
        Slot otherTable = booked.onTable(tables.create(ApiContract.MAX_PARTY_SIZE));

        postBooking(bookings.validBodyForSecondGuest(otherTable))
        .then()
                .statusCode(HttpURLConnection.HTTP_CREATED);
    }

    @Test
    @DisplayName("TC-BKG-23 A booking that clashes with a legacy reservation is rejected")
    @Description("Bookings and legacy reservations share one clash rule: booking a slot a "
            + "reservation holds gets 409 SLOT_TAKEN.")
    @Severity(SeverityLevel.CRITICAL)
    void bookingOverReservation_isRejectedWith409() {
        Slot slot = bookings.slot(tables.create(ApiContract.MAX_PARTY_SIZE));
        reservations.create(reservations.validBodyFor(slot));

        postBooking(bookings.validBody(slot))
        .then()
                .spec(apiError(HttpError.CONFLICT, ApiContract.SLOT_TAKEN));
    }

    @Test
    @DisplayName("TC-BKG-24 A booking just after midnight clashes with a late reservation")
    @Description("The clash rule spans midnight: a reservation starting half a seating before "
            + "midnight blocks a booking a quarter seating after midnight the next day. Only a "
            + "legacy reservation can start this late, since bookings stop at the last seating.")
    @Severity(SeverityLevel.NORMAL)
    void bookingAfterMidnight_clashesWithLateReservation() {
        Slot evening = bookings.slot(tables.create(ApiContract.MAX_PARTY_SIZE));
        LocalTime lateStart = LocalTime.MIDNIGHT.minus(ApiContract.SEATING.dividedBy(2));
        reservations.create(reservations.validBodyFor(evening.at(lateStart)));
        Slot nextMorning = new Slot(evening.tableId(), evening.date().plusDays(1),
                LocalTime.MIDNIGHT.plus(ApiContract.SEATING.dividedBy(4)));

        postBooking(bookings.validBody(nextMorning))
        .then()
                .spec(apiError(HttpError.CONFLICT, ApiContract.SLOT_TAKEN));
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

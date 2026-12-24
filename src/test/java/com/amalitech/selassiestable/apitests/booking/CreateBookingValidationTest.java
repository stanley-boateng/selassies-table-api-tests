package com.amalitech.selassiestable.apitests.booking;

import static com.amalitech.selassiestable.apitests.support.ApiErrorSpec.apiError;
import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.hasKey;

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
import io.qameta.allure.Issue;
import io.qameta.allure.Severity;
import io.qameta.allure.SeverityLevel;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;
import java.net.HttpURLConnection;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

@Feature("Bookings")
@ExtendWith(ApiParameterResolver.class)
class CreateBookingValidationTest {

    private static final int YESTERDAY = -1;
    private static final String KEY_CHARACTER = "k";
    private static final String BLANK = "   ";
    private static final String NOT_JSON = "not json";

    private final RequestSpecification api;
    private final RestaurantCalendar calendar;
    private final TableFixture tables;
    private final BookingFixture bookings;

    CreateBookingValidationTest(RequestSpecification api, RestaurantCalendar calendar) {
        this.api = api;
        this.calendar = calendar;
        this.tables = new TableFixture(api);
        this.bookings = new BookingFixture(api, calendar);
    }

    static Stream<FieldCase> invalidCases() {
        return TestData.read("bookings/invalid-cases.json",
                new TypeReference<List<FieldCase>>() { }).stream();
    }

    static Stream<Integer> daysOutsideBookingWindow() {
        return Stream.of(YESTERDAY, ApiContract.BOOKING_HORIZON_DAYS + 1);
    }

    static Stream<Arguments> invalidKeys() {
        return Stream.of(
                Arguments.of("blank", BLANK),
                Arguments.of("one over the limit",
                        KEY_CHARACTER.repeat(ApiContract.MAX_KEY_LENGTH + 1)));
    }

    @ParameterizedTest(name = "TC-BKG-03 / TC-BKG-08 [{index}] Invalid booking is rejected: {0}")
    @MethodSource("invalidCases")
    @Description("Each missing or invalid field gets 400 VALIDATION_FAILED with the field "
            + "named in 'fields'.")
    @Severity(SeverityLevel.CRITICAL)
    void invalidBooking_isRejectedWith400(FieldCase invalidCase) {
        Slot slot = bookings.slot(tables.create(ApiContract.MAX_PARTY_SIZE));

        post(TestData.toJson(invalidCase.applyTo(bookings.validBody(slot))))
        .then()
                .spec(apiError(HttpError.BAD_REQUEST, ApiContract.VALIDATION_FAILED))
                .body("fields", hasKey(invalidCase.field()));
    }

    @Test
    @DisplayName("TC-BKG-05 A booking on the furthest bookable date is confirmed")
    @Description("Today plus the booking horizon is the last date accepted: it answers 201.")
    @Severity(SeverityLevel.NORMAL)
    void bookingOnFurthestDate_isConfirmed() {
        long tableId = tables.create(ApiContract.MAX_PARTY_SIZE);
        Slot slot = new Slot(tableId, calendar.daysFromToday(ApiContract.BOOKING_HORIZON_DAYS),
                bookings.slot(tableId).time());

        post(TestData.toJson(bookings.validBody(slot)))
        .then()
                .statusCode(HttpURLConnection.HTTP_CREATED);
    }

    @ParameterizedTest(name = "TC-BKG-05 [{index}] Booking {0} days from today is rejected")
    @MethodSource("daysOutsideBookingWindow")
    @Description("Yesterday and the day after the booking horizon get 400 with 'fields.date'.")
    @Severity(SeverityLevel.NORMAL)
    void bookingOutsideDateWindow_isRejectedWith400(int daysFromToday) {
        long tableId = tables.create(ApiContract.MAX_PARTY_SIZE);
        Slot slot = new Slot(tableId, calendar.daysFromToday(daysFromToday),
                bookings.slot(tableId).time());

        post(TestData.toJson(bookings.validBody(slot)))
        .then()
                .spec(apiError(HttpError.BAD_REQUEST, ApiContract.VALIDATION_FAILED))
                .body("fields", hasKey("date"));
    }

    @Test
    @DisplayName("TC-BKG-06 A booking at the last seating is confirmed")
    @Description("A seating that starts exactly at the last seating time answers 201.")
    @Severity(SeverityLevel.NORMAL)
    void bookingAtLastSeating_isConfirmed() {
        Slot slot = bookings.slot(tables.create(ApiContract.MAX_PARTY_SIZE))
                .at(ApiContract.LAST_SEATING);

        post(TestData.toJson(bookings.validBody(slot)))
        .then()
                .statusCode(HttpURLConnection.HTTP_CREATED);
    }

    @Test
    @DisplayName("TC-BKG-06 A booking after the last seating is rejected with 400")
    @Description("A seating one minute after the last seating time gets 400 with "
            + "'fields.time'.")
    @Severity(SeverityLevel.NORMAL)
    void bookingAfterLastSeating_isRejectedWith400() {
        Slot slot = bookings.slot(tables.create(ApiContract.MAX_PARTY_SIZE))
                .at(ApiContract.LAST_SEATING.plus(Duration.ofMinutes(1)));

        post(TestData.toJson(bookings.validBody(slot)))
        .then()
                .spec(apiError(HttpError.BAD_REQUEST, ApiContract.VALIDATION_FAILED))
                .body("fields", hasKey("time"));
    }

    @Test
    @DisplayName("TC-BKG-07 A booking for a time that has already passed is rejected")
    @Description("A seating that started an hour ago, in the restaurant's time zone, gets "
            + "400 VALIDATION_FAILED.")
    @Severity(SeverityLevel.NORMAL)
    void bookingInThePast_isRejectedWith400() {
        LocalDateTime anHourAgo = calendar.anHourAgoToTheMinute();
        Slot slot = new Slot(tables.create(ApiContract.MAX_PARTY_SIZE),
                anHourAgo.toLocalDate(), anHourAgo.toLocalTime());

        post(TestData.toJson(bookings.validBody(slot)))
        .then()
                .spec(apiError(HttpError.BAD_REQUEST, ApiContract.VALIDATION_FAILED));
    }

    @Test
    @DisplayName("TC-BKG-09 The longest allowed Idempotency-Key is accepted")
    @Description("A key exactly at the length limit answers 201. The key starts with a fresh "
            + "UUID, so a rerun against the same API is a new attempt, not a reused key.")
    @Severity(SeverityLevel.NORMAL)
    void keyAtLengthLimit_isAccepted() {
        Slot slot = bookings.slot(tables.create(ApiContract.MAX_PARTY_SIZE));
        String uniqueStart = bookings.newKey();
        String longestKey = uniqueStart
                + KEY_CHARACTER.repeat(ApiContract.MAX_KEY_LENGTH - uniqueStart.length());

        postWithKey(longestKey, TestData.toJson(bookings.validBody(slot)))
        .then()
                .statusCode(HttpURLConnection.HTTP_CREATED);
    }

    @Test
    @DisplayName("TC-BKG-09 A booking without an Idempotency-Key is rejected")
    @Description("A request with no key gets 400 with the header named in 'fields'.")
    @Severity(SeverityLevel.CRITICAL)
    void bookingWithoutKey_isRejectedWith400() {
        Slot slot = bookings.slot(tables.create(ApiContract.MAX_PARTY_SIZE));

        given()
                .spec(api)
                .body(TestData.toJson(bookings.validBody(slot)))
        .when()
                .post(ApiContract.BOOKINGS)
        .then()
                .spec(apiError(HttpError.BAD_REQUEST, ApiContract.VALIDATION_FAILED))
                .body("fields", hasKey(ApiContract.IDEMPOTENCY_KEY));
    }

    @ParameterizedTest(name = "TC-BKG-09 [{index}] Idempotency-Key is rejected: {0}")
    @MethodSource("invalidKeys")
    @Description("A blank key, or one longer than the limit, gets 400 with the header named in "
            + "'fields'.")
    @Severity(SeverityLevel.NORMAL)
    void invalidKey_isRejectedWith400(String description, String key) {
        Slot slot = bookings.slot(tables.create(ApiContract.MAX_PARTY_SIZE));

        postWithKey(key, TestData.toJson(bookings.validBody(slot)))
        .then()
                .spec(apiError(HttpError.BAD_REQUEST, ApiContract.VALIDATION_FAILED))
                .body("fields", hasKey(ApiContract.IDEMPOTENCY_KEY));
    }

    @Test
    @DisplayName("TC-BKG-16 A body that is not JSON is rejected with 400")
    @Description("A body that cannot be read as JSON gets 400 VALIDATION_FAILED.")
    @Severity(SeverityLevel.NORMAL)
    void bodyThatIsNotJson_isRejectedWith400() {
        post(NOT_JSON)
        .then()
                .spec(apiError(HttpError.BAD_REQUEST, ApiContract.VALIDATION_FAILED));
    }

    @Test
    @DisplayName("TC-BKG-16 A body sent as plain text is rejected with 415")
    @Description("A valid booking sent with Content-Type text/plain gets 415 "
            + "UNSUPPORTED_MEDIA_TYPE in the usual error shape. Known defect DEF-01: the "
            + "OpenAPI document does not list this 415, so the contract check fails this test "
            + "until the API documents it.")
    @Severity(SeverityLevel.MINOR)
    @Issue("DEF-01")
    @Tag("known-defect")
    void plainTextBody_isRejectedWith415() {
        Slot slot = bookings.slot(tables.create(ApiContract.MAX_PARTY_SIZE));

        given()
                .spec(api)
                .contentType(ContentType.TEXT)
                .header(ApiContract.IDEMPOTENCY_KEY, bookings.newKey())
                .body(TestData.toJson(bookings.validBody(slot)))
        .when()
                .post(ApiContract.BOOKINGS)
        .then()
                .spec(apiError(HttpError.UNSUPPORTED_MEDIA_TYPE,
                        ApiContract.UNSUPPORTED_MEDIA_TYPE));
    }

    private Response post(String body) {
        return postWithKey(bookings.newKey(), body);
    }

    private Response postWithKey(String key, String body) {
        return given()
                .spec(api)
                .header(ApiContract.IDEMPOTENCY_KEY, key)
                .body(body)
        .when()
                .post(ApiContract.BOOKINGS);
    }
}

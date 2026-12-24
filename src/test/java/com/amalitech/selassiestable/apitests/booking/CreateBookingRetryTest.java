package com.amalitech.selassiestable.apitests.booking;

import static com.amalitech.selassiestable.apitests.support.ApiErrorSpec.apiError;
import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.nullValue;
import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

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
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;
import java.net.HttpURLConnection;
import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@Feature("Bookings")
@ExtendWith(ApiParameterResolver.class)
class CreateBookingRetryTest {

    private static final String REPLAYED = "true";

    private final RequestSpecification api;
    private final TableFixture tables;
    private final BookingFixture bookings;

    CreateBookingRetryTest(RequestSpecification api, RestaurantCalendar calendar) {
        this.api = api;
        this.tables = new TableFixture(api);
        this.bookings = new BookingFixture(api, calendar);
    }

    @Test
    @DisplayName("TC-BKG-10 A retried booking returns the original and books nothing new")
    @Description("Retry safety: sending the same booking twice with the same Idempotency-Key "
            + "answers 201 both times with the same id, body and Location, marks the second "
            + "answer as a replay, and leaves exactly one booking on the table.")
    @Severity(SeverityLevel.BLOCKER)
    void retryWithSameKeyAndBody_returnsOriginalBooking_andCreatesNoSecond() {
        Slot slot = bookings.slot(tables.create(ApiContract.MAX_PARTY_SIZE));
        String key = bookings.newKey();
        String body = TestData.toJson(bookings.validBody(slot));
        Response first = send(key, body)
                .then().statusCode(HttpURLConnection.HTTP_CREATED).extract().response();

        Response retry = send(key, body);

        assertAll(
                () -> assertEquals(HttpURLConnection.HTTP_CREATED, retry.statusCode(), "status"),
                () -> assertEquals(REPLAYED, retry.header(ApiContract.IDEMPOTENT_REPLAYED),
                        "replay header"),
                () -> assertEquals(first.header(ApiContract.LOCATION),
                        retry.header(ApiContract.LOCATION), "Location"),
                () -> assertEquals(first.jsonPath().getMap(""), retry.jsonPath().getMap(""),
                        "body, including the id"),
                () -> assertEquals(1, bookings.countOnTable(slot), "bookings on the table"));
    }

    @Test
    @DisplayName("TC-BKG-11 A retry with the same data in another layout is still a replay")
    @Description("The key ties to the booking's data, not its text: the same fields in reverse "
            + "order and indented answer 201 with the original id and the replay header.")
    @Severity(SeverityLevel.NORMAL)
    void retryWithReorderedBody_isStillAReplay() {
        Slot slot = bookings.slot(tables.create(ApiContract.MAX_PARTY_SIZE));
        String key = bookings.newKey();
        Map<String, Object> body = bookings.validBody(slot);
        long id = bookings.book(key, body).getLong("id");
        String reordered = TestData.toIndentedJson(new LinkedHashMap<>(body).reversed());

        send(key, reordered)
        .then()
                .statusCode(HttpURLConnection.HTTP_CREATED)
                .header(ApiContract.IDEMPOTENT_REPLAYED, equalTo(REPLAYED))
                .body("id", equalTo(Math.toIntExact(id)));
    }

    @Test
    @DisplayName("TC-BKG-12 Reusing a key for a different booking is rejected with 422")
    @Description("A key already used for one booking, sent with a changed party size, gets "
            + "422 KEY_REUSED, and the table still holds only the first booking.")
    @Severity(SeverityLevel.CRITICAL)
    void sameKeyWithDifferentBody_isRejectedWith422() {
        Slot slot = bookings.slot(tables.create(ApiContract.MAX_PARTY_SIZE));
        String key = bookings.newKey();
        Map<String, Object> body = bookings.validBody(slot);
        bookings.book(key, body);
        Map<String, Object> changed = new LinkedHashMap<>(body);
        changed.put("partySize", bookings.partySize() + 1);

        send(key, TestData.toJson(changed))
        .then()
                .spec(apiError(HttpError.UNPROCESSABLE_CONTENT, ApiContract.KEY_REUSED));

        assertEquals(1, bookings.countOnTable(slot), "bookings on the table");
    }

    @Test
    @DisplayName("TC-BKG-13 Retrying a cancelled booking answers 410 and books nothing")
    @Description("After the booking is cancelled, its original request sent again gets "
            + "410 BOOKING_CANCELLED instead of quietly booking the table again.")
    @Severity(SeverityLevel.CRITICAL)
    void retryAfterCancellation_answers410() {
        Slot slot = bookings.slot(tables.create(ApiContract.MAX_PARTY_SIZE));
        String key = bookings.newKey();
        Map<String, Object> body = bookings.validBody(slot);
        bookings.cancel(bookings.book(key, body).getLong("id"));

        send(key, TestData.toJson(body))
        .then()
                .spec(apiError(HttpError.GONE, ApiContract.BOOKING_CANCELLED));

        assertEquals(0, bookings.countOnTable(slot), "bookings on the table");
    }

    @Test
    @DisplayName("TC-BKG-14 A key whose request failed can book once the slot is free")
    @Description("A request refused with 409 does not use up its key: once the other booking "
            + "is cancelled, the same key and body answer 201 with a new booking, not a replay.")
    @Severity(SeverityLevel.NORMAL)
    void keyOfFailedRequest_booksOnceSlotIsFree() {
        Slot slot = bookings.slot(tables.create(ApiContract.MAX_PARTY_SIZE));
        long holderId = bookings.book(slot).getLong("id");
        String key = bookings.newKey();
        String body = TestData.toJson(bookings.validBodyForSecondGuest(slot));
        send(key, body).then().statusCode(HttpURLConnection.HTTP_CONFLICT);
        bookings.cancel(holderId);

        long newId = send(key, body)
        .then()
                .statusCode(HttpURLConnection.HTTP_CREATED)
                .header(ApiContract.IDEMPOTENT_REPLAYED, nullValue())
                .extract().jsonPath().getLong("id");

        assertNotEquals(holderId, newId, "a new booking, not the cancelled one");
    }

    private Response send(String key, String body) {
        return given()
                .spec(api)
                .header(ApiContract.IDEMPOTENCY_KEY, key)
                .body(body)
        .when()
                .post(ApiContract.BOOKINGS);
    }
}

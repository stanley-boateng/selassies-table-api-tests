package com.amalitech.selassiestable.apitests.concurrency;

import static io.restassured.RestAssured.given;
import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.amalitech.selassiestable.apitests.support.ApiContract;
import com.amalitech.selassiestable.apitests.support.ApiParameterResolver;
import com.amalitech.selassiestable.apitests.support.BookingFixture;
import com.amalitech.selassiestable.apitests.support.RestaurantCalendar;
import com.amalitech.selassiestable.apitests.support.SimultaneousCalls;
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
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@Feature("Concurrency")
@ExtendWith(ApiParameterResolver.class)
class ConcurrentBookingTest {

    private static final int SIMULTANEOUS_REQUESTS = 10;
    private static final int EXPECTED_BOOKINGS = 1;

    private final RequestSpecification api;
    private final TableFixture tables;
    private final BookingFixture bookings;

    ConcurrentBookingTest(RequestSpecification api, RestaurantCalendar calendar) {
        this.api = api;
        this.tables = new TableFixture(api);
        this.bookings = new BookingFixture(api, calendar);
    }

    @Test
    @DisplayName("TC-CON-01 Ten diners booking one slot at once get exactly one booking")
    @Description("Ten requests with ten different keys for the same table, date and time, sent "
            + "at the same moment: exactly one answers 201, the other nine 409 SLOT_TAKEN, and "
            + "the table holds one booking.")
    @Severity(SeverityLevel.BLOCKER)
    void simultaneousBookingsOfOneSlot_confirmExactlyOne() {
        Slot slot = bookings.slot(tables.create(ApiContract.MAX_PARTY_SIZE));
        String body = TestData.toJson(bookings.validBody(slot));
        List<Callable<Response>> diners = Collections.nCopies(SIMULTANEOUS_REQUESTS,
                () -> post(bookings.newKey(), body));

        List<Response> responses = SimultaneousCalls.run(diners);

        Map<Integer, Long> statuses = countBy(responses, Response::statusCode);
        assertAll(
                () -> assertEquals(Map.of(
                        HttpURLConnection.HTTP_CREATED, (long) EXPECTED_BOOKINGS,
                        HttpURLConnection.HTTP_CONFLICT, (long) SIMULTANEOUS_REQUESTS - EXPECTED_BOOKINGS),
                        statuses, "responses by status"),
                () -> assertEquals(Map.of(ApiContract.SLOT_TAKEN,
                        (long) SIMULTANEOUS_REQUESTS - EXPECTED_BOOKINGS), countBy(rejected(responses),
                        response -> response.jsonPath().getString("code")),
                        "codes of the rejections"),
                () -> assertEquals(EXPECTED_BOOKINGS, bookings.countOnTable(slot), "bookings on the table"));
    }

    @Test
    @DisplayName("TC-CON-02 One retry arriving ten times at once books once")
    @Description("The same request with the same key, sent ten times at the same moment: every "
            + "201 carries the same booking id, every other answer is 409 REQUEST_IN_PROGRESS "
            + "with Retry-After, and the table holds one booking.")
    @Severity(SeverityLevel.BLOCKER)
    void simultaneousRetriesOfOneRequest_bookOnce() {
        Slot slot = bookings.slot(tables.create(ApiContract.MAX_PARTY_SIZE));
        String key = bookings.newKey();
        String body = TestData.toJson(bookings.validBody(slot));
        List<Callable<Response>> retries =
                Collections.nCopies(SIMULTANEOUS_REQUESTS, () -> post(key, body));

        List<Response> responses = SimultaneousCalls.run(retries);

        List<Response> rejected = rejected(responses);
        assertAll(
                () -> assertEquals(EXPECTED_BOOKINGS, countBy(confirmed(responses),
                        response -> response.jsonPath().getLong("id")).size(),
                        "distinct booking ids among the 201s"),
                () -> assertTrue(rejected.stream().allMatch(ConcurrentBookingTest::inProgress),
                        "every other answer is 409 REQUEST_IN_PROGRESS with Retry-After"),
                () -> assertEquals(EXPECTED_BOOKINGS, bookings.countOnTable(slot), "bookings on the table"));
    }

    private Response post(String key, String body) {
        return given()
                .spec(api)
                .header(ApiContract.IDEMPOTENCY_KEY, key)
                .body(body)
        .when()
                .post(ApiContract.BOOKINGS);
    }

    private static List<Response> confirmed(List<Response> responses) {
        return responses.stream()
                .filter(response -> response.statusCode() == HttpURLConnection.HTTP_CREATED)
                .toList();
    }

    private static List<Response> rejected(List<Response> responses) {
        return responses.stream()
                .filter(response -> response.statusCode() != HttpURLConnection.HTTP_CREATED)
                .toList();
    }

    private static boolean inProgress(Response response) {
        return response.statusCode() == HttpURLConnection.HTTP_CONFLICT
                && ApiContract.REQUEST_IN_PROGRESS.equals(response.jsonPath().getString("code"))
                && response.header(ApiContract.RETRY_AFTER) != null;
    }

    private static <K> Map<K, Long> countBy(List<Response> responses,
                                            Function<Response, K> key) {
        return responses.stream().collect(Collectors.groupingBy(key, Collectors.counting()));
    }
}

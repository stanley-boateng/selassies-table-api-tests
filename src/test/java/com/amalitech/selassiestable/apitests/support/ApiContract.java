package com.amalitech.selassiestable.apitests.support;

import java.time.Duration;

/** Facts from the API's OpenAPI spec and design note that the tests rely on. */
public final class ApiContract {

    public static final String TABLES = "/api/tables";
    public static final String RESERVATIONS = "/api/reservations";
    public static final String BOOKINGS = "/api/bookings";

    /** Header a booking request must carry; the same value on a retry means the same attempt. */
    public static final String IDEMPOTENCY_KEY = "Idempotency-Key";

    /** How long a party holds its table. Two seatings on one table clash when closer than this. */
    public static final Duration SEATING = Duration.ofHours(2);

    /** The largest party, and the most seats a table can have. */
    public static final int MAX_PARTY_SIZE = 20;

    /** An id no resource has: the API numbers resources from 1 and keeps them in memory. */
    public static final long UNKNOWN_ID = Long.MAX_VALUE;

    public static final String VALIDATION_FAILED = "VALIDATION_FAILED";
    public static final String NOT_FOUND = "NOT_FOUND";
    public static final String SLOT_TAKEN = "SLOT_TAKEN";

    private ApiContract() {
    }
}

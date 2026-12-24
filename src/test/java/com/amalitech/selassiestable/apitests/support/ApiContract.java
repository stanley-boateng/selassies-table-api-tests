package com.amalitech.selassiestable.apitests.support;

import java.time.Duration;
import java.time.LocalTime;

/** Facts from the API's OpenAPI spec and design note that the tests rely on. */
public final class ApiContract {

    /** Collection path of the tables. */
    public static final String TABLES = "/api/tables";
    /** Path of one table. */
    public static final String TABLE_BY_ID = TABLES + "/{id}";
    /** Path of the free-table lookup. */
    public static final String AVAILABILITY = TABLES + "/availability";
    /** Collection path of the legacy reservations. */
    public static final String RESERVATIONS = "/api/reservations";
    /** Collection path of the bookings. */
    public static final String BOOKINGS = "/api/bookings";
    /** Path of one booking. */
    public static final String BOOKING_BY_ID = BOOKINGS + "/{id}";
    /** Path of one booking's history. */
    public static final String BOOKING_HISTORY = BOOKING_BY_ID + "/history";

    /** Header on a 201 that points at the new resource. */
    public static final String LOCATION = "Location";

    /** Header on a 405 that lists the methods the path does accept. */
    public static final String ALLOW = "Allow";

    /** Header a booking request must carry; the same value on a retry means the same attempt. */
    public static final String IDEMPOTENCY_KEY = "Idempotency-Key";

    /** The longest idempotency key the API accepts. */
    public static final int MAX_KEY_LENGTH = 255;

    /** Header set to {@code true} on a 201 that replays an earlier booking. */
    public static final String IDEMPOTENT_REPLAYED = "Idempotent-Replayed";

    /** Header on a 409 REQUEST_IN_PROGRESS: seconds to wait before retrying. */
    public static final String RETRY_AFTER = "Retry-After";

    /** How long a party holds its table. Two seatings on one table clash when closer than this. */
    public static final Duration SEATING = Duration.ofHours(2);

    /** The latest start time a booking may have, so the seating ends by midnight. */
    public static final LocalTime LAST_SEATING = LocalTime.MIDNIGHT.minus(SEATING);

    /** How many days ahead of today a booking may be made. */
    public static final int BOOKING_HORIZON_DAYS = 90;

    /** The largest party, and the most seats a table can have. */
    public static final int MAX_PARTY_SIZE = 20;

    /** An id no resource has: the API numbers resources from 1 and keeps them in memory. */
    public static final long UNKNOWN_ID = Long.MAX_VALUE;

    /** Error code for a request that breaks a field rule; {@code fields} names the field. */
    public static final String VALIDATION_FAILED = "VALIDATION_FAILED";
    /** Error code for an id or table that does not exist. */
    public static final String NOT_FOUND = "NOT_FOUND";
    /** Error code for a seating that overlaps one already held on the table. */
    public static final String SLOT_TAKEN = "SLOT_TAKEN";
    /** Error code for a retry that arrives while the first attempt is still running. */
    public static final String REQUEST_IN_PROGRESS = "REQUEST_IN_PROGRESS";
    /** Error code for an idempotency key sent again with a different body. */
    public static final String KEY_REUSED = "KEY_REUSED";
    /** Error code for a booking that has been cancelled. */
    public static final String BOOKING_CANCELLED = "BOOKING_CANCELLED";
    /** Error code for a party larger than the table's seats. */
    public static final String PARTY_TOO_LARGE = "PARTY_TOO_LARGE";
    /** Error code for a method the path does not accept. */
    public static final String METHOD_NOT_ALLOWED = "METHOD_NOT_ALLOWED";
    /** Error code for a body sent with a media type other than JSON. */
    public static final String UNSUPPORTED_MEDIA_TYPE = "UNSUPPORTED_MEDIA_TYPE";

    private ApiContract() {
    }
}

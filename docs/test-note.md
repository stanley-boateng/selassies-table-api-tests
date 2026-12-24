# Test note: Selassie's Table API

## Coverage

205 automated tests, run with `mvn clean test` against the running API. The full case list is in
[test-plan.md](test-plan.md).

| Area | Test classes | Plan IDs |
|---|---|---|
| Bookings: create, validation, retry safety, double booking, read, list, cancel, history | 8 classes in `booking` | TC-BKG-01 to 40 |
| Legacy reservations: create, read and list, change, delete | 4 classes in `reservation` | TC-RES-01 to 31 |
| Tables: add, read, list, change, remove | 5 classes in `table` | TC-TBL-01 to 31 |
| Free-table lookup | `availability.TableAvailabilityTest` | TC-AVL-01 to 04 |
| Wrong method, unknown path, OpenAPI contract | `general`, `support.OpenApiContractTest` | TC-GEN-01 to 03 |
| Simultaneous bookings and retries | `concurrency.ConcurrentBookingTest` | TC-CON-01, 02 |
| Test helpers (config, calendar, field cases, simultaneous calls) | unit tests in `support` | none |

Every response is checked for:

- its status;
- the `Location` header on a 201, and `Idempotent-Replayed` on a retry;
- the full body against the request that was sent;
- the API's OpenAPI document, through a filter on every request.

Every error response is also checked for the whole `ApiError` shape: `status`, `error`, `code`,
`message`, `timestamp` and `fields`.

**Result of the last run:** 203 pass and 2 fail. Both failures are known defect
[DEF-01](defects.md#def-01). The API answers 400 for a non-numeric id and 415 for a non-JSON
body, and its OpenAPI document lists neither status. The tests stay failing until the API
documents them.

## Rationale

- **Risk first.** The two failures that cost the restaurant most are a retried request that
  books twice and two parties on one table. They are TC-BKG-10 and TC-BKG-20, marked BLOCKER,
  and the concurrency tests repeat both under real parallel load.
- **Equivalence partitions and boundaries.** Each field is tested on both sides of every limit:
  - party size 0, 1, 20 and 21;
  - text of 100 and 101 characters;
  - a phone number of 6, 7, 15 and 16 digits;
  - the last seating, 22:00 and 22:01;
  - the date window, yesterday, today + 90 and today + 91;
  - the clash window, exactly 2 hours apart and 1 hour 59 minutes apart.

  Boundaries come from the contract constants in `ApiContract`, not from typed-in times.
- **Data-driven tests, no hard-coding.**
  - Request bodies and invalid and valid cases live in JSON and CSV under
    `src/test/resources/testdata`.
  - The base URL and time zone come from `config.properties`, overridable by `API_BASE_URL` and
    `RESTAURANT_TIME_ZONE`.
  - Dates are offsets from "today" in the restaurant's time zone, so the suite never goes stale.
- **Independent tests.** Each test creates its own table, so tests share no slots, can run in
  any order and can run again against the same API. The suite was run three times in a row
  against one instance.
- **One class per operation, given/when/then.** Allure shows each test's plan ID, a description
  and a severity, with every request and response attached.

## Improvement: concurrency tests

The brief's retry and double-booking tests send their requests one after another. That cannot
catch the most likely real failure: two requests checking the slot at the same moment, both
seeing it free and both booking it. I added TC-CON-01 and TC-CON-02:

- **TC-CON-01:** ten diners book one slot at the same instant. Exactly one gets 201 and nine get
  409 `SLOT_TAKEN`, and the table ends with one booking.
- **TC-CON-02:** one request is retried ten times at once. Every 201 carries the same booking
  id, and every other answer is 409 `REQUEST_IN_PROGRESS` with `Retry-After`. One booking
  exists.

`SimultaneousCalls` starts each call on a virtual thread and opens one start gate only once every
call is waiting. Its own unit test proves the calls really overlap.

A second improvement is the OpenAPI contract filter. Asserting on fields one by one cannot see a
status or field the contract doesn't declare; the filter checks every response, and it found
DEF-01.

## Waitlist plan

When the waitlist ships, the bookings contract will grow, so the suite is built to absorb it:

1. **Contract first.** Refresh `src/test/resources/openapi/selassies-table-api.json` from the
   new `/v3/api-docs`. Any response that drifts from the new contract then fails its test.
2. **Existing tests keep passing.** The body checks ignore extra fields on purpose, so a new
   field such as `waitlistPosition` breaks nothing.
3. **New test classes, one per operation:**
   - joining the waitlist for a full slot;
   - promotion when a booking is cancelled, with the oldest waiting party first;
   - leaving the waitlist;
   - a joining request retried with the same `Idempotency-Key`.
4. **Risk cases:**
   - a cancellation and a new booking for the same slot at the same moment, using
     `SimultaneousCalls`;
   - promotion when the waiting party is too large for the freed table;
   - joining the waitlist for a slot that is in fact free.
5. **Data:** new `testdata/waitlist/` JSON files, reusing `FieldCase` for invalid input.

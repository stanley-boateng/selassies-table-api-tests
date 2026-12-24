# Test plan: Selassie's Table Reservations API

| Document control | |
|---|---|
| Version | 1.0 |
| Last updated | 2026-12-24 |
| Owner | Stanley Boateng |
| Status | Draft, written before the suite. Updated whenever testing reveals a new case |

## 1. Introduction

Selassie's Table is a busy restaurant. Its booking app depends on a Spring Boot API that lists
tables, takes reservations and, since the Spring Web Fundamentals lab, books tables in a way
that is safe to retry. The last untested release let two parties arrive for the same table at
the same time.

This plan describes an automated API test suite that runs against that API on every push. It
proves that:

1. A repeated create request never produces a second booking (retry safety).
2. A table already held for an overlapping time is refused with 409 (no double booking).
3. Every endpoint keeps the contract in `docs/openapi.json` of the API repository: status codes,
   headers and response bodies, including the error shape.

The API under test is the author's own submission for the Spring Web Fundamentals lab
(`spring-web-a-selassies-table`). Its source is not changed to make a test pass. A test that
finds a defect stays failing and is recorded in the test note.

## 2. Scope and objectives

### 2.1 In scope

| Resource | Method and path | Why it is in scope |
|---|---|---|
| Bookings | `POST /api/bookings` | The retry-safe create. Highest risk |
| | `GET /api/bookings/{id}` | Reads what was booked; 410 after cancelling |
| | `GET /api/bookings?date=` | The app's view of the night |
| | `DELETE /api/bookings/{id}` | Soft cancel; frees the slot |
| | `GET /api/bookings/{id}/history` | The audit trail the owner asked for |
| Reservations (existing routes) | `GET`, `POST /api/reservations`, `GET`, `PUT`, `DELETE /api/reservations/{id}` | The routes the current app depends on. They now share the clash rule |
| Tables | `GET`, `POST /api/tables`, `GET`, `PUT`, `DELETE /api/tables/{id}` | Fixtures for every other test, and existing contract |
| Availability | `GET /api/tables/availability` | Tells the app which tables it can offer |
| Cross-cutting | Error shape, 405, 415 | One error shape is part of the contract |

Together these cover GET, POST, PUT and DELETE.

### 2.2 Objectives

- Every endpoint above has at least one positive case and the negative and edge cases its rules
  call for.
- Every response is checked for status, the relevant headers and the body fields the contract
  promises, and is validated against the OpenAPI schema.
- The suite runs in Docker and in GitHub Actions on every push. A failing test fails the build.
- An Allure report is produced on every run.

### 2.3 Out of scope

| Item | Reason |
|---|---|
| Performance, load and stress testing | Not part of this module. A JMeter suite would be the next step |
| Security and authentication | The API has none (a documented known gap). Nothing to test yet |
| 500 `INTERNAL_ERROR` | Cannot be triggered from outside without changing the API |
| Data surviving a restart | Storage is in memory by design; a restart clears it |
| More than one API instance | Locks and keys are in memory; the API supports one instance only |
| The booking app's UI | API-level suite only |
| Swagger UI and `/v3/api-docs` | Documentation, not part of the business contract |

## 3. Test approach and techniques

### 3.1 Approach

- Automated, black-box functional tests over HTTP, written with REST Assured and JUnit 6 in
  given/when/then form. Postman was used first to explore the endpoints and is kept as a
  companion collection.
- **Risk-based priority.** Cases are ranked by harm to the restaurant:

  | Priority | Area | Harm if broken |
  |---|---|---|
  | P1 | Retry safety, double booking | A ghost booking or two parties at one table |
  | P2 | Validation, not-found, cancellation, error shape | The app cannot tell a guest what went wrong |
  | P3 | Tables, availability, lists | Wrong options offered; noticed quickly |

- **Equivalence partitioning** splits each input into valid and invalid classes, with one test
  value per class.
- **Boundary value analysis** tests each limit and the first value past it. The limits in this
  API are:

  | Input | Valid range | Values tested |
  |---|---|---|
  | `partySize` | 1 to 20 | 0, 1, 20, 21 |
  | Party size against table seats | party ≤ seats | seats, seats + 1 |
  | Booking date | today to today + 90 days | yesterday, today + 90, today + 91 |
  | Booking start time | not in the past, not after 22:00 | 22:00, 22:01, earlier today |
  | Clash window (existing seating at 19:00) | under 2 hours apart clashes | 17:00, 17:01, 19:00, 20:59, 21:00 |
  | `guestName` | 1 to 100 characters | blank, 1, 100, 101 |
  | Booking `phone` | 7 to 15 digits, starts with 0 or + and a country code | 6, 7, 15 and 16 digits, after a 0 and after a +; letters; + with a 0 country code |
  | `Idempotency-Key` | 1 to 255 characters | missing, blank, 255, 256 |
  | Table `seats` | 1 to 20 | 0, 1, 20, 21 |
  | Table `label`, `area` | 1 to 100 characters | blank, 100, 101 |

- **Contract checks without brittleness.** Tests assert the fields the contract promises, one by
  one, and validate each response against the OpenAPI schema. They never compare a whole JSON
  payload as text. A field added later (for example by the coming waitlist) does not fail an
  unrelated test.

### 3.2 Test data and independence

- **No hard-coded values in test classes.** The base URL comes from configuration
  (`api.baseUrl` in `config.properties`, overridden by the `API_BASE_URL` environment variable).
  Inputs live in JSON and CSV files under `src/test/resources/testdata/` and feed parameterized
  tests.
- **Dates are relative.** Test data stores offsets such as "7 days ahead", turned into real dates
  at run time using the restaurant's time zone (Africa/Accra). The suite never goes stale.
- **Each test owns its data.** A test that needs a free slot first creates its own table with
  `POST /api/tables` and books against it. Tests never depend on seed data, each other or run
  order. Every booking uses a new UUID as its `Idempotency-Key`, except where a test reuses one
  on purpose.

### 3.3 How every case is checked

Unless a row says otherwise:

- **Success responses:** status code, `Content-Type: application/json`, every field of the body
  compared with what was sent (or the stored state), and the response validated against the
  OpenAPI schema.
- **Creates (201):** a `Location` header ending in `/{resource}/{id}`. A follow-up `GET` of that
  location returns the same body.
- **Error responses:** the `ApiError` shape: `status` equals the HTTP status, `error` is the
  reason phrase, `code` is the documented code, `message` is non-blank, `timestamp` is an
  ISO-8601 date-time, and `fields` names each invalid input (empty object otherwise).

## 4. Endpoints under test

| Method | Path | Success | Documented errors |
|---|---|---|---|
| POST | `/api/bookings` (header `Idempotency-Key`) | 201 + `Location`; replay adds `Idempotent-Replayed: true` | 400, 404, 409 `SLOT_TAKEN` / `REQUEST_IN_PROGRESS` + `Retry-After`, 410, 422 `KEY_REUSED` / `PARTY_TOO_LARGE` |
| GET | `/api/bookings/{id}` | 200 | 404, 410 |
| GET | `/api/bookings?date=` | 200, confirmed only, by time | 400 |
| DELETE | `/api/bookings/{id}` | 204, also when repeated | 404 |
| GET | `/api/bookings/{id}/history` | 200, events oldest first | 404 |
| GET | `/api/tables/availability?date=&time=&partySize=` | 200, smallest table first | 400 |
| GET | `/api/reservations` (`?date=` optional) | 200 | 400 |
| POST | `/api/reservations` | 201 + `Location` | 400, 404, 409 |
| GET | `/api/reservations/{id}` | 200 | 404 |
| PUT | `/api/reservations/{id}` | 200 | 400, 404, 409 |
| DELETE | `/api/reservations/{id}` | 204 | 404 |
| GET | `/api/tables` | 200 | |
| POST | `/api/tables` | 201 + `Location` | 400 |
| GET | `/api/tables/{id}` | 200 | 404 |
| PUT | `/api/tables/{id}` | 200 | 400, 404 |
| DELETE | `/api/tables/{id}` | 204 | 404 |

## 5. Test cases

**Shared precondition:** the API is running and reachable at the configured base URL. "Own
table" means a table the test created first (20 seats unless the case says otherwise). "Valid
booking" means a booking body from `testdata/bookings/base-booking.json` for the own table,
14 days ahead at 19:00, with a new `Idempotency-Key`.

**Actual result** is recorded per run in the Allure report, against each test ID. Pass and
fail results are not copied into this table.

### 5.1 The two critical tests

| Guarantee | Test ID | Test class and method |
|---|---|---|
| A repeated create never produces a duplicate | TC-BKG-10 | `CreateBookingRetryTest#retryWithSameKeyAndBody_returnsOriginalBooking_andCreatesNoSecond` |
| A table taken for the requested slot is rejected | TC-BKG-20 | `CreateBookingConflictTest#bookingOverlappingSlot_isRejectedWith409SlotTaken` |

### 5.2 POST /api/bookings: create

| ID | Scenario and steps | Type | Precondition | Test data | Expected result |
|---|---|---|---|---|---|
| TC-BKG-01 | Book a free table | Positive | Own table | Valid booking | 201; `Location` ends `/api/bookings/{id}`; body has `id`, sent fields, `status: CONFIRMED`; no `Idempotent-Replayed` header; `GET` of `Location` returns the same body |
| TC-BKG-02 | Valid values at the field limits | Edge | Own table with 20 seats | `testdata/bookings/valid-cases.json`: partySize 1, 20; name of 100 characters; phone of 7 or 15 digits after a 0 or a +, or with a country code | 201 for each; body echoes the sent fields |
| TC-BKG-03 | Party size outside 1 to 20 | Negative | Own table | partySize 0, 21 | 400 `VALIDATION_FAILED`; `fields.partySize` present |
| TC-BKG-04 | Party larger than the table | Negative | Own table, 4 seats | partySize 4 (201), 5 | 5: 422 `PARTY_TOO_LARGE` |
| TC-BKG-05 | Date limits | Edge / Negative | Own table | yesterday, today + 90, today + 91 | today + 90: 201; others: 400 with `fields.date` |
| TC-BKG-06 | Last seating limit | Edge / Negative | Own table | 22:00, 22:01 | 22:00: 201; 22:01: 400 with `fields.time` |
| TC-BKG-07 | Start earlier today (in the past) | Negative | Own table | today, an hour before now | 400 `VALIDATION_FAILED` |
| TC-BKG-08 | Missing or invalid fields, one at a time | Negative | Own table | `testdata/bookings/invalid-cases.json`: each required field missing; name blank or 101 characters; phone of 6 or 16 digits after a 0 or a +, letters, or + with a 0 country code; malformed date or time | 400; `fields` names the field |
| TC-BKG-09 | `Idempotency-Key` limits | Edge / Negative | Own table | key missing, blank, 255 characters, 256 characters | 255: 201; others: 400 with `fields.Idempotency-Key` |
| **TC-BKG-10** | **Retry safety.** Send a valid booking. Send it again with the same key and the same body. List the bookings for that date | **Positive (P1)** | Own table | Valid booking, one key | Both 201 with the same `id`, body and `Location`; second response has `Idempotent-Replayed: true`; the date list holds exactly one booking for that table and time |
| TC-BKG-11 | Retry with the same key and a reordered or re-spaced JSON body | Edge | Own table | Same values, fields in another order | 201, same `id`, `Idempotent-Replayed: true` |
| TC-BKG-12 | Same key, different body | Negative | Valid booking made with key K | Same key, partySize changed | 422 `KEY_REUSED`; still one booking |
| TC-BKG-13 | Retry after the booking was cancelled | Negative | Booking made, then `DELETE`d | Original key and body | 410 `BOOKING_CANCELLED`; no new booking |
| TC-BKG-14 | Key from a failed request, same body after the slot frees up | Edge | Slot held by another booking; request with key K gets 409; that booking is cancelled | Key K, same body | 201: a failed request does not use up its key |
| TC-BKG-15 | Unknown table | Negative | None | tableId that does not exist | 404 `NOT_FOUND` |
| TC-BKG-16 | Body is not JSON / wrong media type | Negative | None | Body `not json`; `Content-Type: text/plain` | 400 `VALIDATION_FAILED`; 415 `UNSUPPORTED_MEDIA_TYPE` |
| **TC-BKG-20** | **Double booking.** Book the own table at 19:00. Book the same table, same date, 19:00, with a new key and another guest | **Negative (P1)** | Own table | Two valid bookings, two keys | Second: 409 `SLOT_TAKEN`; `message` names the table, time and date; first booking unchanged on `GET`; date list holds one booking |
| TC-BKG-21 | Clash window boundaries around a 19:00 booking | Edge | Own table booked at 19:00 | 17:00, 17:01, 20:59, 21:00 | 17:00: 201; 17:01: 409; 20:59: 409; 21:00: 201 |
| TC-BKG-22 | Same time, different table | Positive | Two own tables; first booked at 19:00 | Second table at 19:00 | 201 |
| TC-BKG-23 | Clash with a legacy reservation | Negative | Own table with a reservation at 19:00 via `POST /api/reservations` | Booking at 19:00 | 409 `SLOT_TAKEN` |
| TC-BKG-24 | Clash across midnight | Edge | Own table with a legacy reservation at 23:00 on day D (bookings cannot start after 22:00, so only a reservation can run past midnight) | Booking on D + 1 at 00:30 | 409 `SLOT_TAKEN` |

### 5.3 Reading, listing and cancelling bookings

| ID | Scenario and steps | Type | Precondition | Test data | Expected result |
|---|---|---|---|---|---|
| TC-BKG-30 | Read a booking | Positive | Booking made | Its id | 200; body equals the create response |
| TC-BKG-31 | Read an unknown or malformed id | Negative | None | id that does not exist; `abc` | 404 `NOT_FOUND`; 400 `VALIDATION_FAILED` |
| TC-BKG-32 | List bookings for a date | Positive | Own table: bookings at 21:00 and 18:00 on one date | That date | 200; both present, 18:00 before 21:00; every entry `CONFIRMED` and on that date |
| TC-BKG-33 | List a date with no bookings | Edge | None | A date offset that no other test data uses | 200; `[]` |
| TC-BKG-34 | List with a missing or malformed date | Negative | None | no `date`; `24-12-2026` | 400 `VALIDATION_FAILED` |
| TC-BKG-35 | Cancel a booking | Positive | Booking made | Its id | 204, empty body; `GET` then gives 410 `BOOKING_CANCELLED`; the date list no longer holds it |
| TC-BKG-36 | Cancel twice | Edge | Booking cancelled | Same id | 204 again; history still holds one `CANCELLED` event |
| TC-BKG-37 | Cancelling frees the slot | Positive | Booking at 19:00, then cancelled | New booking for 19:00, new key | 201 |
| TC-BKG-38 | Cancel an unknown booking | Negative | None | id that does not exist | 404 `NOT_FOUND` |
| TC-BKG-39 | History of a booking | Positive | Booking made, then cancelled | Its id | 200; two events, `CREATED` then `CANCELLED`; each `at` is a date-time; snapshots show `CONFIRMED` then `CANCELLED` |
| TC-BKG-40 | History of an unknown booking | Negative | None | id that does not exist | 404 `NOT_FOUND` |

### 5.4 Availability

| ID | Scenario and steps | Type | Precondition | Test data | Expected result |
|---|---|---|---|---|---|
| TC-AVL-01 | Free tables for a party | Positive | Own tables with 2 and 20 seats, both free | partySize 2 at a free time | 200; includes both own tables; list ordered by seats, smallest first |
| TC-AVL-02 | A booked table is not offered | Positive | Own table booked at 19:00 | Same date, 19:30 | 200; that table absent |
| TC-AVL-03 | Only tables that fit are offered | Edge | Own tables with 19 and 20 seats, both free | partySize 20 | 200; 20-seat table present, 19-seat table absent; every listed table has at least 20 seats |
| TC-AVL-04 | Invalid parameters | Negative | None | `testdata/availability/invalid-queries.json`: each parameter missing; partySize 0, 21, not a number; malformed date or time. Also time 22:01; date yesterday, today + 91 | 400 `VALIDATION_FAILED`; `fields` names the parameter |

### 5.5 Reservations (existing routes)

| ID | Scenario and steps | Type | Precondition | Test data | Expected result |
|---|---|---|---|---|---|
| TC-RES-01 | Make a reservation | Positive | Own table | `testdata/reservations/valid-cases.json` | 201; `Location` ends `/api/reservations/{id}`; body echoes the sent fields with an `id` |
| TC-RES-02 | Invalid fields | Negative | Own table | `testdata/reservations/invalid-cases.json`: required fields missing; partySize 0, 21; name blank or 101 characters | 400; `fields` names the field |
| TC-RES-03 | Unknown table | Negative | None | tableId that does not exist | 404 `NOT_FOUND` |
| TC-RES-04 | Slot taken by another reservation | Negative | Own table reserved at 19:00 | Second reservation at 19:00 | 409 `SLOT_TAKEN` |
| TC-RES-05 | Slot taken by a booking | Negative | Own table booked at 19:00 | Reservation at 20:00 | 409 `SLOT_TAKEN` |
| TC-RES-06 | Legacy rules unchanged: date in the past is accepted | Edge | Own table | yesterday | 201 (documented legacy behaviour) |
| TC-RES-10 | Fetch one reservation | Positive | Reservation made | Its id | 200; body equals the create response |
| TC-RES-11 | Fetch an unknown reservation | Negative | None | id that does not exist | 404 `NOT_FOUND` |
| TC-RES-12 | List reservations, all and by date | Positive | Reservation made on a date | no filter; that date | 200; contains the reservation; dated list holds only that date |
| TC-RES-13 | List with a malformed date | Negative | None | `2026/12/24` | 400 `VALIDATION_FAILED` |
| TC-RES-20 | Change a reservation | Positive | Reservation made | New time and party size | 200; body shows the changes; `GET` shows them too |
| TC-RES-21 | Move a reservation within its own window | Edge | Reservation at 19:00 | Same table at 19:30 | 200 (it does not clash with itself) |
| TC-RES-22 | Move onto a taken slot | Negative | Two reservations on the own table, 17:00 and 20:00 | Move the 17:00 one to 19:00 | 409 `SLOT_TAKEN`; original unchanged |
| TC-RES-23 | Change with invalid fields | Negative | Reservation made | Invalid values from `invalid-cases.json` | 400 |
| TC-RES-24 | Change an unknown reservation, or point it at an unknown table | Negative | Reservation made for the second case | Unknown id; unknown tableId | 404 `NOT_FOUND` |
| TC-RES-30 | Delete a reservation | Positive | Reservation made | Its id | 204; `GET` then 404 |
| TC-RES-31 | Delete an unknown reservation | Negative | None | id that does not exist | 404 `NOT_FOUND` |

### 5.6 Tables

| ID | Scenario and steps | Type | Precondition | Test data | Expected result |
|---|---|---|---|---|---|
| TC-TBL-01 | Add a table | Positive | None | `testdata/tables/base-table.json`, 20 seats | 201; `Location` ends `/api/tables/{id}`; body echoes label, seats, area |
| TC-TBL-02 | Invalid table | Negative | None | `testdata/tables/invalid-cases.json`: label or area missing, blank or 101 characters; seats missing, 0, 21 or not a number | 400; `fields` names the field |
| TC-TBL-03 | Values at the field limits | Edge | None | `testdata/tables/valid-cases.json`: seats 1, 20; label 1 and 100 characters; area 100 characters | 201; body echoes the sent fields |
| TC-TBL-10 | List and fetch tables | Positive | Own table | Its id | List contains it; `GET` returns it |
| TC-TBL-11 | Fetch an unknown table | Negative | None | id that does not exist | 404 `NOT_FOUND` |
| TC-TBL-20 | Change a table | Positive | Own table | `testdata/tables/update-changes.json` | 200; same id; changes visible on `GET` |
| TC-TBL-21 | Change with invalid values, or an unknown table | Negative | Own table | Invalid values; unknown id | 400; 404 |
| TC-TBL-30 | Remove a table | Positive | Own table | Its id | 204; `GET` then 404 |
| TC-TBL-31 | Remove an unknown table | Negative | None | id that does not exist | 404 `NOT_FOUND` |

### 5.7 Cross-cutting

| ID | Scenario and steps | Type | Precondition | Test data | Expected result |
|---|---|---|---|---|---|
| TC-GEN-01 | Wrong verb on a path | Negative | None | `testdata/general/wrong-methods.csv`: `PATCH /api/bookings/{id}`, `PUT /api/bookings`, `DELETE /api/tables` | 405 `METHOD_NOT_ALLOWED`; `Allow` header lists exactly the allowed verbs |
| TC-GEN-02 | Unknown path | Negative | None | `/api/unknown` | 404 `NOT_FOUND` in the `ApiError` shape |
| TC-GEN-03 | Every response matches the OpenAPI spec | Positive | None | The API's OpenAPI document, saved in `src/test/resources/openapi`, applied as a filter to every request in the suite; request checks off so negative tests can send bad input | No undocumented status and no schema violation in any response; unit tests prove the check rejects a wrongly typed field and an undocumented status |

### 5.8 Concurrency (improvement beyond the brief)

The incident the owner described, two parties at one table, is a race: two requests arrive
together and both pass the clash check. The tests above send one request at a time and cannot
catch it.

| ID | Scenario and steps | Type | Precondition | Test data | Expected result |
|---|---|---|---|---|---|
| TC-CON-01 | 10 different diners book the same table and slot at the same moment | Edge (P1) | Own table | 10 valid bodies, 10 keys, sent in parallel | Exactly one 201, nine 409 `SLOT_TAKEN`; the date list holds one booking |
| TC-CON-02 | One diner's retry arrives 10 times at once | Edge (P1) | Own table | One body, one key, sent 10 times in parallel | Every response is 201 with the same `id` or 409 `REQUEST_IN_PROGRESS` with `Retry-After`; exactly one booking exists |

## 6. Environment and tools

| Item | Version or value |
|---|---|
| API under test | `spring-web-a-selassies-table` 1.0.0 (Spring Boot 4.1.2, Java 21), in-memory storage, time zone Africa/Accra |
| Base URL | `api.baseUrl` in `config.properties`, overridden by `API_BASE_URL`. Never written in a test class |
| Java and build | JDK 21, Maven |
| Test libraries | REST Assured, JUnit 6 (Jupiter, parameterized tests), Allure JUnit (allure-jupiter) and Allure REST Assured, OpenAPI response validation. Exact versions are pinned in `pom.xml` |
| Exploration | Postman, collection in `postman/` |
| Reporting | Allure report, generated on every run |
| Pipeline | Docker (test suite image), GitHub Actions on every push |

**How to run.** Start the API, then run `mvn clean test` in this repository and
`mvn allure:serve` to open the report. To run in Docker: `docker compose up --build`, which starts
the API and the suite together. The same steps run in GitHub Actions; the workflow fails when a
test fails and uploads the report as an artifact.

**Entry criteria:** the API answers `GET /api/tables` with 200.
**Exit criteria:** every P1 case passes. Any failing case is either fixed in the test (when the
test was wrong) or recorded as a defect in the test note (when the API is wrong).

## 7. Deliverables

- This test plan.
- The REST Assured suite (Maven project) with test data under `src/test/resources/testdata/`.
- The Postman collection used for exploration.
- `Dockerfile`, `docker-compose.yml` and the GitHub Actions workflow.
- The Allure report from each pipeline run, plus a sample in the repository.
- The test note: what is and is not covered, the reasons for the chosen scenarios and
  assertions, and how the suite absorbs the waitlist feature.

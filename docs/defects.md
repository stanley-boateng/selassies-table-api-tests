# Defect log: Selassie's Table API

Defects found by this suite in the API under test. The API is not changed to make a test pass:
a defect stays open, and its tests stay failing, until the API is fixed.

| ID | Title | Severity | Status | Found by |
|---|---|---|---|---|
| [DEF-01](#def-01) | OpenAPI document leaves out the 400 and 415 answers the API gives | Minor | Open | TC-GEN-03, through TC-BKG-31 and TC-BKG-16 |

## DEF-01

**Title:** OpenAPI document leaves out the 400 and 415 answers the API gives

| Field | Value |
|---|---|
| Severity | Minor: the API behaves correctly; its contract is incomplete |
| Priority | Medium: clients and tests built from the spec treat these answers as unknown |
| Status | Open |
| Target | Fixed before the January 2027 live review |
| Found | 2026-12-24 |
| Environment | API on `main` at commit `637857e`, run locally on port 8080; OpenAPI document from `/v3/api-docs` (copy in `src/test/resources/openapi/selassies-table-api.json`) |
| Found by | TC-GEN-03 (every response checked against the OpenAPI document), in TC-BKG-31 and TC-BKG-16 |

**Summary.** The API answers 400 `VALIDATION_FAILED` when a path id is not a number, and 415
`UNSUPPORTED_MEDIA_TYPE` when a body is not sent as JSON. Both answers are correct and keep
the `ApiError` shape, but the OpenAPI document does not declare them, so a response that
follows the API's own rules breaks its published contract.

**Steps to reproduce**

1. Start the API.
2. `GET /api/bookings/abc`.
3. `POST /api/bookings` with `Content-Type: text/plain`, any `Idempotency-Key` and a valid
   booking as the body.
4. Compare each status with the responses listed for the operation in `/v3/api-docs`.

**Expected.** Every status the API answers with is listed for its operation in the OpenAPI
document.

**Actual.**

- Step 2 answers 400; the document lists only 200, 404 and 410 for `GET /api/bookings/{id}`.
- Step 3 answers 415; the document lists 201, 400, 404, 409, 410 and 422 for
  `POST /api/bookings`.

Validator output from the test run:

```text
validation.response.status.unknown: Response status 400 not defined for path '/api/bookings/{id}'.
validation.response.status.unknown: Response status 415 not defined for path '/api/bookings'.
```

**Scope.** The same gap affects every matching route, checked by hand against the running API
on 2026-12-24:

| Answer | Routes that give it without declaring it |
|---|---|
| 400 for an id that is not a number | `GET` and `DELETE` on `/api/tables/{id}`, `/api/reservations/{id}` and `/api/bookings/{id}`; `GET /api/bookings/{id}/history` |
| 415 for a body that is not JSON | `POST /api/tables`, `PUT /api/tables/{id}`, `POST /api/reservations`, `PUT /api/reservations/{id}`, `POST /api/bookings` |

The suite's tests reach two of these routes, so two tests fail: TC-BKG-31
(`GetBookingTest.malformedId_isRejectedWith400`) and TC-BKG-16
(`CreateBookingValidationTest.plainTextBody_isRejectedWith415`). Both carry the Allure link
`DEF-01`. Each asserts the API's correct behaviour, the 400 or 415 with the `ApiError` body,
not the defect: they fail only on the OpenAPI contract check, and they pass with no change once
the document lists these statuses.

**Suggested fix.** Spring raises both errors before a controller runs, so one springdoc
`OpenApiCustomizer` can add a 400 to every operation with a path id and a 415 to every
operation with a request body, both pointing at the `ApiError` schema. Then extend the API's
`ApiSpecTest` to expect them and regenerate its `docs/openapi.json`, both in the API repository.

**Retest.** Refresh `src/test/resources/openapi/selassies-table-api.json` from the fixed API's
`/v3/api-docs` and run `mvn clean test`; TC-BKG-31 and TC-BKG-16 should pass.

## Observations

Behaviour worth a note that is not clearly a defect, so it has no failing test:

- `POST /api/tables/availability` answers 405 with `Allow: GET, PUT, DELETE`. The path also
  matches `/api/tables/{id}`, so Spring offers that route's methods too, but a `PUT` there
  would fail because `availability` is not an id. A client reading the header is misled.

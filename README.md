# Selassie's Table API tests

Automated API tests for the Selassie's Table reservations API, written with REST Assured, JUnit 6
and Allure.

- [Test plan](docs/test-plan.md)
- [Test note: coverage, rationale, improvement, waitlist plan](docs/test-note.md)
- [Defect log](docs/defects.md)

## What is here

| Path | Contents |
|---|---|
| `src/test/java/.../booking`, `reservation`, `table`, `availability`, `general`, `concurrency` | Test classes, one per API operation |
| `src/test/java/.../support` | Configuration, fixtures, contract checks and their unit tests |
| `src/test/resources/testdata` | Request bodies and data-driven cases (JSON, CSV) |
| `src/test/resources/openapi` | The API's OpenAPI document; every response is checked against it |
| `postman/` | Companion Postman collection and local environment |
| `api/` | Copy of the API under test, used by CI and Docker; `api/SOURCE_COMMIT` names the commit it was copied from |
| `.github/workflows/api-tests.yml` | CI: runs the suite on every push and publishes the Allure report |

## Run locally

Requires Java 21 and Maven, with the API running.

```powershell
mvn -B -f api/pom.xml "-Dmaven.test.skip=true" package
```

```powershell
java -jar (Get-ChildItem api/target/*.jar).FullName
```

In a second terminal:

```powershell
mvn clean test
```

```powershell
npx allure@3 generate target/allure-results --output target/allure-report
```

Then open `target/allure-report/index.html`.

### Configuration

| Setting | Default (`config.properties`) | Override |
|---|---|---|
| API base URL | `http://localhost:8080` | env `API_BASE_URL` or `-Dapi.baseUrl=...` |
| API port | `8080` (the API's `server.port`) | env `SERVER_PORT` when starting the API |
| Restaurant time zone | `Africa/Accra` | env `RESTAURANT_TIME_ZONE` |

The base URL's port must match the API's port. CI and `docker-compose.yml` set both from one value
(`SERVER_PORT` in the workflow, `API_PORT` in compose), so they cannot drift; the vendored copy in
`api/` keeps its source's `application.properties` unchanged.

## Run with Docker

```powershell
docker compose up --build --exit-code-from tests
```

This builds and starts the API, waits until it answers, and runs the suite against it. The exit
code is the suite's result, and Allure results land in `target/allure-results`.

## CI

`.github/workflows/api-tests.yml` runs on every push and pull request. It:

1. builds and starts the API from `api/` and waits until it answers;
2. runs `mvn test` without the tests tagged `known-defect`, so any other failing test fails the
   build; the `known-defect` tests (DEF-01) then run in their own step that reports but does
   not gate;
3. always generates the Allure report and uploads it, with the raw results, Surefire reports and
   the API log, as the `api-test-results` artifact;
4. in a second job, runs the same suite through `docker compose`;
5. on `main`, publishes the Allure report to GitHub Pages, even when tests fail.

The report's address is `https://<owner>.github.io/<repo>/`. Pages must be turned on once:
**Settings → Pages → Source: GitHub Actions**.

## Postman

Import `postman/selassies-table.postman_collection.json` and
`postman/local.postman_environment.json`, then run the collection in order. Or use Newman:

```powershell
npx newman run postman/selassies-table.postman_collection.json -e postman/local.postman_environment.json
```

## Code style

Java files use 4-space indentation, the convention of the API under test, rather than the
Google Style default of 2. In REST Assured chains, `.when()` and `.then()` sit one level out so
the given/when/then blocks stand out.

## Known defects

[DEF-01](docs/defects.md#def-01): the API's OpenAPI document leaves out the 400 and 415 answers
it gives. Two tests, TC-BKG-16 and TC-BKG-31, fail until the API documents them. They are
tagged `known-defect`; `mvn clean test` runs them, and CI runs them in a step that does not gate.
They assert the API's correct behaviour, not the defect, so they pass unchanged once it is fixed.
The fix is due before the January 2027 live review.

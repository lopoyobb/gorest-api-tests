# GoRest API Automation Tests

Automated API tests for the [GoRest](https://gorest.co.in/) `/users` endpoint, built with **Java 17, REST Assured and JUnit 5**.

## How to run

**Prerequisites:** Java 17+, Maven 3.8+, and a free GoRest access token (https://gorest.co.in/consumer/login).

```bash
git clone https://github.com/lopoyobb/gorest-api-tests.git
cd gorest-api-tests
cp .env.example .env          # Windows cmd: copy .env.example .env, then put your token in .env
mvn clean test
```

`.env` format:

```
GOREST_API_TOKEN=your_token_here
```

`.env` is listed in `.gitignore`, so the token is never committed. If there is no `.env` file, the token is read from the `GOREST_API_TOKEN` environment variable instead, which makes it easy to use in CI. If neither is set, the tests fail at once with a clear message.

## Test report

Every `mvn clean test` run saves a new HTML report. Open the newest file in `result/` in any browser; no extra tools are needed.

```
result/
├── result_2026-11-28_18-21-19.html
└── result_2026-11-28_18-25-20.html   # one file per run, named by start date and time
```

The report shows:

- **Summary**: a green "All tests passed" or a red "X test(s) failed" banner, and the number of passed, failed and skipped tests with the total time.
- **One row per test**: a readable name (`shouldReturn404ForUnknownId` becomes "Should return 404 for unknown id"), the result and the duration.
- **For a failed test**: the error message (for example `Expected status code <200> but was <404>`) and every HTTP call the test made, with method, URL, request body, status and response body. A failure can be understood from the report alone, without re-running the test.

Two folders are involved:

| Folder | What it is | In git? |
|---|---|---|
| `src/test/.../report/` | The code that builds the report | Yes |
| `result/` | The generated reports, one per run | No (listed in `.gitignore`) |

`result/` is outside `target/`, so `mvn clean` does not delete older reports. Request headers are never recorded, so the API token never appears in a report. The standard Maven reports are still written to `target/surefire-reports/`.

## Project structure

```
├── AGENTS.md                             # rules for AI coding assistants
├── README.md
├── pom.xml
├── .env.example                          # template for the API token
├── result/                               # generated HTML reports, one per run (not committed)
└── src/
    ├── main/java/com/kchatchawan/gorest/
    │   ├── client/UserClient.java        # API client: every HTTP call to /users
    │   ├── constants/Endpoints.java      # base URI and endpoint paths
    │   └── model/User.java               # request/response model (Jackson POJO)
    ├── test/java/com/kchatchawan/gorest/
    │   ├── assertion/UserAssertions.java # reusable assertion helpers
    │   ├── data/TestDataFactory.java     # dynamic test data
    │   ├── report/                       # builds the HTML test report
    │   │   ├── TestReportExtension.java  #   JUnit extension: collects results, writes the file
    │   │   ├── HttpCallRecorder.java     #   REST Assured filter: records each test's HTTP calls
    │   │   └── ReportHtml.java           #   turns the results into one HTML page
    │   └── tests/UserApiTest.java        # test scenarios
    └── test/resources/schemas/           # JSON schemas: user.json, user-list.json
```

## Architecture decisions

| Decision | Why |
|---|---|
| **API client layer** (`UserClient`) | Tests never touch the base URL, token or headers. A shared `request()` spec builds them once, so if the API changes, only the client changes. Each method returns the raw `Response` so a test can assert on any status, including errors. |
| **Two constructors on the client** | The default constructor reads the token from `.env`. The second one accepts any token, which lets the 401 test run with an invalid token without changing any other code. |
| **Model class** (`User`) | Request bodies are built from a typed object rather than hand-written JSON. `@JsonInclude(NON_NULL)` leaves out null fields, which is how the "missing name" case is sent. `@JsonIgnoreProperties(ignoreUnknown = true)` keeps the model working if the API adds fields. |
| **Status code constants** (`HttpStatus.SC_*`) | Tests use `SC_CREATED`, `SC_NOT_FOUND` and so on instead of magic numbers, so the expected result reads as intent. The constants come from Apache `httpcore`, which REST Assured already brings in. |
| **Assertion helpers** (`UserAssertions`) | `assertUserMatches` checks status, the JSON schema, and all four fields in one place and is shared by POST, GET and PUT. `assertUserList` checks the list endpoint against a schema. `assertValidationError` checks a 422 and confirms that the expected field is reported. |
| **Three levels of validation** | Every successful response is checked for **status code**, **schema** and **data**. The schemas in `src/test/resources/schemas/` check structure: required fields, types, allowed values (`gender`, `status`) and the 200-character name limit. The field checks then confirm the values are the ones the test sent. A schema catches a broken response shape even when the values look right. |
| **Dynamic test data** (`TestDataFactory`) | Only the email is random (UUID), because GoRest requires unique emails. The other fields are fixed so results are easy to reproduce. Negative tests start from `validUser()` and break one field each, so every test checks exactly one rule. |
| **Test isolation and cleanup** | Each test creates its own user and does not depend on other tests or on existing data. `@AfterEach` deletes any user a test created. |
| **Logging on failure** | `log().ifValidationFails()` prints the full request and response only when an assertion fails. Passing runs stay quiet, and the token is not printed on every run. |
| **Framework in `src/main`, tests in `src/test`** | The client, model and endpoints are reusable code that does not depend on JUnit, so they could be packaged and used by other test projects. Assertions, test data and test classes are test-only code. |
| **HTML test report** (`report/`) | `TestReportExtension` is a JUnit extension that writes a new `result/result_<date>_<time>.html` after each run. `HttpCallRecorder` is a REST Assured filter that keeps the HTTP calls of the current test, so a failure can be understood without re-running it. It lives in test code and does not change the client. |
| **Rules for AI assistants** (`AGENTS.md`) | AI coding tools read this file before they change the code. It describes the request flow, the structure that must be kept, and what must not be changed (no direct HTTP calls in tests, no secrets in code or logs, no weakened assertions). An AI then works like a team member who follows the same conventions, not one who reorganises the project. |

## Test scenarios (18)

Each test also has a Javadoc comment in `UserApiTest` that states what it does and what result it expects.

### Happy path (CRUD)

| # | Test | Expected | Why |
|---|---|---|---|
| 1 | `shouldGetUsers` | 200 | The list endpoint is reachable |
| 2 | `shouldCreateNewUser` | 201, body matches request | Core create flow; id is returned |
| 3 | `shouldGetUserById` | 200, body matches created user | Data written by POST can be read back |
| 4 | `shouldUpdateUser` | 200, body has the new values | PUT really changes the stored user |
| 5 | `shouldDeleteUser` | 204, then GET returns 404 | Delete really removes the user, not just returns 204 |

### Error handling

| # | Test | Expected | Why |
|---|---|---|---|
| 6 | `shouldRejectInvalidToken` | 401 | Write operations are protected |
| 7 | `shouldReturn404ForUnknownId` | 404 | Unknown resources are handled correctly |
| 8 | `shouldRejectDuplicateEmail` | 422, field `email` | The email uniqueness rule is enforced |
| 9 | `shouldRejectMissingName` | 422, field `name` | Required field validation |
| 10 | `shouldRejectInvalidGender` | 422, field `gender` | Enum validation (only male/female) |
| 11 | `shouldRejectInvalidEmail` | 422, field `email` | Format validation |

### Edge cases

| # | Test | Expected | Why |
|---|---|---|---|
| 12 | `shouldRejectEmptyName` | 422, field `name` | `""` is sent as a value, which is different from leaving `name` out (test 9) |
| 13 | `shouldAcceptNameAtMaxLength` | 201, full name stored | Boundary value: exactly 200 characters, the limit, must be accepted |
| 14 | `shouldRejectNameOverMaxLength` | 422, field `name` | Boundary value: 201 characters, one over the limit, must be rejected |
| 15 | `shouldRejectInvalidStatus` | 422, field `status` | Enum validation (only active/inactive) |
| 16 | `shouldReturn404WhenUpdatingUnknownUser` | 404 | PUT must not create a user that does not exist |
| 17 | `shouldReturn404WhenDeletingUnknownUser` | 404 | DELETE on a missing user is reported, not silently accepted |
| 18 | `shouldRejectDeleteWithInvalidToken` | 401, then GET still 200 | DELETE is protected too, and the rejected request really changed nothing |

The negative cases cover the three main ways a client can be wrong: not authorised (401), wrong resource (404) and invalid data (422). The edge cases test the limits: boundary values (200 / 201 characters, found by probing the API), empty versus missing values, and write operations on users that do not exist. Authentication is checked on both POST and DELETE.

## Risks and assumptions

- **Finding: email uniqueness is case-sensitive.** After creating `abc@test.com`, GoRest also accepts `ABC@TEST.COM` (201). Most systems treat emails as case-insensitive, so in a real project I would raise this with the team. It is not a test here, because the expected behaviour is not specified.
- **Live third-party API.** The tests call the real GoRest service. During development GoRest returned `502 Bad Gateway` for several hours, and every test failed even though the code was correct. Results depend on GoRest being available.
- **Deprecation header.** GoRest v2 responses include a `deprecation` header, so the v2 API may change or be retired.
- **Shared public data.** Other people use the same API at the same time. That is why tests create their own data and never rely on existing users.

## What I would do with more time

- **Mock server (WireMock)** for fast, stable runs that do not depend on GoRest being up, and keep the live tests as a smaller smoke suite.
- **Environment config file** (e.g. `config/dev.properties`) instead of the `BASE_URI` constant in `Endpoints`, so the same tests can run against different environments.
- **Split test classes** into `UserCrudTest` and `UserValidationTest`, and add JUnit `@Tag`s (smoke / regression).
- **Automatic cleanup** in the client, so that any user created by a test is tracked and deleted, including when a negative test unexpectedly succeeds.
- **Parameterized tests** for the 422 cases, which share the same pattern.
- **CI pipeline** (GitHub Actions) that runs the tests on every push, with the token stored as a secret.
- **Allure** if charts and trends across runs are needed; the built-in report keeps one file per run but does not compare them.
- A `BaseClient` once more resources (posts, comments, todos) are added.

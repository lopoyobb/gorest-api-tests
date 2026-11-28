# GoRest API Automation Tests

Automated API tests for the [GoRest](https://gorest.co.in/) `/users` endpoint, built with **Java 17, REST Assured and JUnit 5**.

## How to run

**Prerequisites:** Java 17+, Maven 3.8+, and a free GoRest access token (https://gorest.co.in/consumer/login).

```bash
git clone <this-repo-url>
cd gorest-api-tests
cp .env.example .env          # then put your token in .env
mvn clean test
```

`.env` format:

```
GOREST_API_TOKEN=your_token_here
```

`.env` is listed in `.gitignore`, so the token is never committed. If there is no `.env` file, the token is read from the `GOREST_API_TOKEN` environment variable instead, which makes it easy to use in CI. If neither is set, the tests fail at once with a clear message.

Test reports are written to `target/surefire-reports/`.

## Project structure

```
├── AGENTS.md                             # rules for AI coding assistants
├── README.md
├── pom.xml
├── .env.example                          # template for the API token
└── src/
    ├── main/java/com/kchatchawan/gorest/
    │   ├── client/UserClient.java        # API client: every HTTP call to /users
    │   ├── constants/Endpoints.java      # base URI and endpoint paths
    │   └── model/User.java               # request/response model (Jackson POJO)
    └── test/java/com/kchatchawan/gorest/
        ├── assertion/UserAssertions.java # reusable assertion helpers
        ├── data/TestDataFactory.java     # dynamic test data
        └── tests/UserApiTest.java        # test scenarios
```

## Architecture decisions

| Decision | Why |
|---|---|
| **API client layer** (`UserClient`) | Tests never touch the base URL, token or headers. A shared `request()` spec builds them once, so if the API changes, only the client changes. Each method returns the raw `Response` so a test can assert on any status, including errors. |
| **Two constructors on the client** | The default constructor reads the token from `.env`. The second one accepts any token, which lets the 401 test run with an invalid token without changing any other code. |
| **Model class** (`User`) | Request bodies are built from a typed object rather than hand-written JSON. `@JsonInclude(NON_NULL)` leaves out null fields, which is how the "missing name" case is sent. `@JsonIgnoreProperties(ignoreUnknown = true)` keeps the model working if the API adds fields. |
| **Status code constants** (`HttpStatus.SC_*`) | Tests use `SC_CREATED`, `SC_NOT_FOUND` and so on instead of magic numbers, so the expected result reads as intent. The constants come from Apache `httpcore`, which REST Assured already brings in. |
| **Assertion helpers** (`UserAssertions`) | `assertUserMatches` checks status, id and all four fields in one place and is shared by POST, GET and PUT. `assertValidationError` checks a 422 and confirms that the expected field is reported. |
| **Dynamic test data** (`TestDataFactory`) | Only the email is random (UUID), because GoRest requires unique emails. The other fields are fixed so results are easy to reproduce. Negative tests start from `validUser()` and break one field each, so every test checks exactly one rule. |
| **Test isolation and cleanup** | Each test creates its own user and does not depend on other tests or on existing data. `@AfterEach` deletes any user a test created. |
| **Logging on failure** | `log().ifValidationFails()` prints the full request and response only when an assertion fails. Passing runs stay quiet, and the token is not printed on every run. |
| **Framework in `src/main`, tests in `src/test`** | The client, model and endpoints are reusable code that does not depend on JUnit, so they could be packaged and used by other test projects. Assertions, test data and test classes are test-only code. |
| **Rules for AI assistants** (`AGENTS.md`) | AI coding tools read this file before they change the code. It describes the request flow, the structure that must be kept, and what must not be changed (no direct HTTP calls in tests, no secrets in code or logs, no weakened assertions). An AI then works like a team member who follows the same conventions, not one who reorganises the project. |

## Test scenarios (11)

### Happy path (CRUD)

| # | Test | Expected | Why |
|---|---|---|---|
| 1 | `shouldGetUsers` | 200 | The list endpoint is reachable |
| 2 | `shouldCreateNewUser` | 201, body matches request | Core create flow; id is returned |
| 3 | `shouldGetUserById` | 200, body matches created user | Data written by POST can be read back |
| 4 | `shouldUpdateUser` | 200, body has the new values | PUT really changes the stored user |
| 5 | `shouldDeleteUser` | 204, then GET returns 404 | Delete really removes the user, not just returns 204 |

### Error handling and edge cases

| # | Test | Expected | Why |
|---|---|---|---|
| 6 | `shouldRejectInvalidToken` | 401 | Write operations are protected |
| 7 | `shouldReturn404ForUnknownId` | 404 | Unknown resources are handled correctly |
| 8 | `shouldRejectDuplicateEmail` | 422, field `email` | The email uniqueness rule is enforced |
| 9 | `shouldRejectMissingName` | 422, field `name` | Required field validation |
| 10 | `shouldRejectInvalidGender` | 422, field `gender` | Enum validation (only male/female) |
| 11 | `shouldRejectInvalidEmail` | 422, field `email` | Format validation |

The negative cases cover the three main ways a client can be wrong: not authorised (401), wrong resource (404) and invalid data (422).

## Risks and assumptions

- **Live third-party API.** The tests call the real GoRest service. During development GoRest returned `502 Bad Gateway` for several hours, and every test failed even though the code was correct. Results depend on GoRest being available.
- **Deprecation header.** GoRest v2 responses include a `deprecation` header, so the v2 API may change or be retired.
- **Shared public data.** Other people use the same API at the same time. That is why tests create their own data and never rely on existing users.

## What I would do with more time

- **Mock server (WireMock)** for fast, stable runs that do not depend on GoRest being up, and keep the live tests as a smaller smoke suite.
- **Environment config file** (e.g. `config/dev.properties`) instead of the `BASE_URI` constant in `Endpoints`, so the same tests can run against different environments.
- **Split test classes** into `UserCrudTest` and `UserValidationTest`, and add JUnit `@Tag`s (smoke / regression).
- **JSON schema validation** to check the full response structure, not only selected fields.
- **Automatic cleanup** in the client, so that any user created by a test is tracked and deleted, including when a negative test unexpectedly succeeds.
- **Parameterized tests** for the 422 cases, which share the same pattern.
- **CI pipeline** (GitHub Actions) that runs the tests on every push, with the token stored as a secret.
- **Reporting** with Allure for readable test reports.
- A `BaseClient` once more resources (posts, comments, todos) are added.

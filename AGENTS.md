# AGENTS.md

Instructions for AI coding assistants (Claude Code, Copilot, Cursor and others).
Read this file before you change anything in this repository.

## What this project is

An API test suite for the GoRest `/users` endpoint (Java 17, REST Assured, JUnit 5, Maven).
There is no application code here; the only product is the tests.

## Request flow

```
UserApiTest  →  TestDataFactory builds a User
             →  UserClient sends the HTTP request to GoRest
             →  UserAssertions checks the Response
             →  @AfterEach deletes any user the test created
```

## Structure (keep it as it is)

| Location | Responsibility |
|---|---|
| `src/main/.../client/UserClient.java` | The only place that makes HTTP calls. Returns `Response` and does not assert. |
| `src/main/.../model/User.java` | Request/response model. |
| `src/main/.../constants/Endpoints.java` | Base URI and endpoint paths. |
| `src/test/.../data/TestDataFactory.java` | All test data. Only the email is random. |
| `src/test/.../assertion/UserAssertions.java` | Reusable assertions. |
| `src/test/resources/schemas/` | JSON schemas for user responses. Update them if the API response shape changes. |
| `src/test/.../report/` | HTML test report, a new `result/result_<date>_<time>.html` per run. New test classes add `@ExtendWith(TestReportExtension.class)`. |
| `src/test/.../tests/` | Test classes. |

## Rules

**Do not:**
- move, rename or delete packages, classes or files listed above without the owner's approval;
- call REST Assured (`given()`) directly from a test; add a method to `UserClient` instead;
- hard-code URLs, tokens or headers in tests;
- read, print, log or commit `.env` or the token;
- commit generated reports in `result/`;
- make a test depend on another test or on data that already exists in GoRest;
- weaken or delete an assertion to make a failing test pass.

**Always:**
- clean up every user a test creates (via `createdUserId` and `@AfterEach`);
- use `HttpStatus.SC_*` constants for status codes, not numbers;
- follow the existing naming: test methods are `should...`, constants are `UPPER_CASE`;
- update the scenario table in `README.md` when you add or remove a test;
- run `mvn clean test` and confirm it passes before you finish.

If GoRest returns 5xx, the problem is the live service, not the code: report it, and do not change tests to work around it.

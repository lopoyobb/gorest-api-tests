package com.kchatchawan.gorest.assertion;

import static io.restassured.module.jsv.JsonSchemaValidator.matchesJsonSchemaInClasspath;
import static org.apache.http.HttpStatus.SC_OK;
import static org.apache.http.HttpStatus.SC_UNPROCESSABLE_ENTITY;
import static org.hamcrest.Matchers.*;

import com.kchatchawan.gorest.model.User;
import io.restassured.response.Response;

/**
 * Reusable checks on API responses, shared by the tests so each rule is written once.
 */
public final class UserAssertions {

    private static final String USER_SCHEMA = "schemas/user.json";
    private static final String USER_LIST_SCHEMA = "schemas/user-list.json";

    private UserAssertions() {
    }

    /**
     * Checks the status code, that the body matches the user JSON schema (types, required fields, allowed values),
     * and that name, email, gender and status match the expected user.
     */
    public static void assertUserMatches(Response response, int expectedStatus, User expected) {
        response.then().log().ifValidationFails()
                .statusCode(expectedStatus)
                .body(matchesJsonSchemaInClasspath(USER_SCHEMA))
                .body("id", notNullValue())
                .body("name", equalTo(expected.getName()))
                .body("email", equalTo(expected.getEmail()))
                .body("gender", equalTo(expected.getGender()))
                .body("status", equalTo(expected.getStatus()));
    }

    /** Checks that the API returned 200 and a list in which every item matches the user JSON schema. */
    public static void assertUserList(Response response) {
        response.then().log().ifValidationFails()
                .statusCode(SC_OK)
                .body(matchesJsonSchemaInClasspath(USER_LIST_SCHEMA));
                
    }

    /** Checks that the API returned 422 and listed the given field as invalid. */
    public static void assertValidationError(Response response, String field) {
        response.then().log().ifValidationFails()
                .statusCode(SC_UNPROCESSABLE_ENTITY)
                .body("field", hasItem(field));
    }
}
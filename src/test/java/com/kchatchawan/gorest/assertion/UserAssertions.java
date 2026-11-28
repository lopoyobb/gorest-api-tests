package com.kchatchawan.gorest.assertion;

import static org.apache.http.HttpStatus.SC_UNPROCESSABLE_ENTITY;
import static org.hamcrest.Matchers.*;

import com.kchatchawan.gorest.model.User;
import io.restassured.response.Response;

public final class UserAssertions {

    private UserAssertions() {
    }

    public static void assertUserMatches(Response response, int expectedStatus, User expected) {
        response.then().log().ifValidationFails()
                .statusCode(expectedStatus)
                .body("id", notNullValue())
                .body("name", equalTo(expected.getName()))
                .body("email", equalTo(expected.getEmail()))
                .body("gender", equalTo(expected.getGender()))
                .body("status", equalTo(expected.getStatus()));
    }

    public static void assertValidationError(Response response, String field) {
        response.then().log().ifValidationFails()
                .statusCode(SC_UNPROCESSABLE_ENTITY)
                .body("field", hasItem(field));
    }
}
package com.kchatchawan.gorest.tests;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import com.kchatchawan.gorest.client.UserClient;
import com.kchatchawan.gorest.data.TestDataFactory;
import com.kchatchawan.gorest.model.User;
import io.restassured.response.Response;

import static com.kchatchawan.gorest.assertion.UserAssertions.assertValidationError;
import static com.kchatchawan.gorest.assertion.UserAssertions.assertUserMatches;

/**
 * CRUD and validation scenarios for the GoRest /users endpoint.
 */
public class UserApiTest {

    private Integer createdUserId;
    private final UserClient userClient = new UserClient();

    @AfterEach
    void cleanUp() {
        if (createdUserId == null) {
            return;
        }
        userClient.deleteUser(createdUserId).then().log().ifValidationFails().statusCode(204);
    }

    @Test
    void shouldGetUsers() {
        userClient.getUsers().then().statusCode(200);

    }

    @Test
    void shouldCreateNewUser() {
        User bodyData = TestDataFactory.validUser();
        Response created = userClient.createUser(bodyData);
        assertUserMatches(created, 201, bodyData);

        createdUserId = created.path("id");
    }

    @Test
    void shouldGetUserById() {
        User bodyData = TestDataFactory.validUser();

        Response created = userClient.createUser(bodyData);
        createdUserId = created.path("id");

        Response response = userClient.getUserById(createdUserId);

        assertUserMatches(response, 200, bodyData);
    }

    @Test
    void shouldUpdateUser() {
        User bodyData = TestDataFactory.validUser();
        Response created = userClient.createUser(bodyData);
        createdUserId = created.path("id");

        User updated = TestDataFactory.validUser();
        updated.setName("UpdatedTester");
        updated.setStatus("inactive");

        Response response = userClient.updateUser(createdUserId, updated);

        assertUserMatches(response, 200, updated);
    }

    @Test
    void shouldDeleteUser() {
        User bodyData = TestDataFactory.validUser();
        Response created = userClient.createUser(bodyData);
        Integer id = created.path("id");

        userClient.deleteUser(id).then().statusCode(204);
        userClient.getUserById(id).then().statusCode(404);
    }

    @Test
    void shouldRejectInvalidToken() {
        UserClient badClient = new UserClient("invalid-token");
        badClient.createUser(TestDataFactory.validUser()).then().statusCode(401);
    }

    @Test
    void shouldReturn404ForUnknownId() {
        userClient.getUserById(999999999).then().statusCode(404);
    }

    @Test
    void shouldRejectDuplicateEmail() {
        User first = TestDataFactory.validUser();
        Response created = userClient.createUser(first);
        created.then().statusCode(201);
        createdUserId = created.path("id");

        User duplicate = TestDataFactory.validUser();
        duplicate.setEmail(first.getEmail());

        assertValidationError(userClient.createUser(duplicate), "email");
    }

    @Test
    void shouldRejectMissingName() {
        User user = TestDataFactory.validUser();
        user.setName(null);
        assertValidationError(userClient.createUser(user), "name");
    }

    @Test
    void shouldRejectInvalidGender() {
        User user = TestDataFactory.validUser();
        user.setGender("unknown");
        assertValidationError(userClient.createUser(user), "gender");
    }

    @Test
    void shouldRejectInvalidEmail() {
        User user = TestDataFactory.validUser();
        user.setEmail("not a correct email");
        assertValidationError(userClient.createUser(user), "email");
    }

}

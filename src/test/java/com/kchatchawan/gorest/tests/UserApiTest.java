package com.kchatchawan.gorest.tests;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import com.kchatchawan.gorest.client.UserClient;
import com.kchatchawan.gorest.data.TestDataFactory;
import com.kchatchawan.gorest.model.User;
import com.kchatchawan.gorest.report.TestReportExtension;
import io.restassured.response.Response;

import static com.kchatchawan.gorest.assertion.UserAssertions.assertUserList;
import static com.kchatchawan.gorest.assertion.UserAssertions.assertValidationError;
import static com.kchatchawan.gorest.assertion.UserAssertions.assertUserMatches;
import static org.apache.http.HttpStatus.*;

/**
 * CRUD, error-handling and edge-case scenarios for the GoRest /users endpoint.
 */
@ExtendWith(TestReportExtension.class)
public class UserApiTest {

    // Id of the user a test created; @AfterEach deletes it. JUnit creates a new instance per test, so it is never shared.
    private Integer createdUserId;

    private static final int MAX_NAME_LENGTH = 200;
    private static final int UNKNOWN_ID = 999999999;
    private final UserClient userClient = new UserClient();

    /** Deletes the user created by the test (if any) so no test data is left in GoRest. Expects 204. */
    @AfterEach
    void cleanUp() {
        if (createdUserId == null) {
            return;
        }
        userClient.deleteUser(createdUserId).then().log().ifValidationFails().statusCode(SC_NO_CONTENT);
    }

    /**
     * Test: GET /users. Expected: 200 and every user in the list matches the user JSON schema.
     */
    @Test
    void shouldGetUsers() {
        assertUserList(userClient.getUsers());
    }

    /**
     * Test: POST /users with a valid user. Expected: 201, an id is returned and the body matches what was sent.
     */
    @Test
    void shouldCreateNewUser() {
        User bodyData = TestDataFactory.validUser();
        Response created = userClient.createUser(bodyData);
        // Saved before asserting, so @AfterEach still deletes the user if an assertion fails.
        createdUserId = created.path("id");

        assertUserMatches(created, SC_CREATED, bodyData);
    }

    /**
     * Test: create a user, then GET it by id. Expected: 200 and the same data that was created.
     */
    @Test
    void shouldGetUserById() {
        User bodyData = TestDataFactory.validUser();

        Response created = userClient.createUser(bodyData);
        createdUserId = created.path("id");

        Response response = userClient.getUserById(createdUserId);

        assertUserMatches(response, SC_OK, bodyData);
    }

    /**
     * Test: create a user, then PUT a new name and status. Expected: 200 and the body has the new values.
     */
    @Test
    void shouldUpdateUser() {
        User bodyData = TestDataFactory.validUser();
        Response created = userClient.createUser(bodyData);
        createdUserId = created.path("id");

        User updated = TestDataFactory.validUser();
        updated.setName("UpdatedTester");
        updated.setStatus("inactive");

        Response response = userClient.updateUser(createdUserId, updated);

        assertUserMatches(response, SC_OK, updated);
    }

    /**
     * Test: create a user, DELETE it, then GET it again. Expected: 204 on delete, then 404, so the user is really gone.
     * Uses a local id (not createdUserId) so @AfterEach does not try to delete it a second time.
     */
    @Test
    void shouldDeleteUser() {
        User bodyData = TestDataFactory.validUser();
        Response created = userClient.createUser(bodyData);
        Integer id = created.path("id");

        userClient.deleteUser(id).then().statusCode(SC_NO_CONTENT);
        userClient.getUserById(id).then().statusCode(SC_NOT_FOUND);
    }

    /**
     * Test: POST /users with an invalid token. Expected: 401, write operations require a valid token.
     */
    @Test
    void shouldRejectInvalidToken() {
        UserClient badClient = new UserClient("invalid-token");
        badClient.createUser(TestDataFactory.validUser()).then().statusCode(SC_UNAUTHORIZED);
    }

    /**
     * Test: GET a user id that does not exist. Expected: 404.
     */
    @Test
    void shouldReturn404ForUnknownId() {
        userClient.getUserById(UNKNOWN_ID).then().statusCode(SC_NOT_FOUND);
    }

    /**
     * Test: create a user, then create another with the same email. Expected: 422 with field "email" (email must be unique).
     */
    @Test
    void shouldRejectDuplicateEmail() {
        User first = TestDataFactory.validUser();
        Response created = userClient.createUser(first);
        created.then().statusCode(SC_CREATED);
        createdUserId = created.path("id");

        User duplicate = TestDataFactory.validUser();
        duplicate.setEmail(first.getEmail());

        assertValidationError(userClient.createUser(duplicate), "email");
    }

    /**
     * Test: POST a user without a name. Expected: 422 with field "name" (name is required).
     */
    @Test
    void shouldRejectMissingName() {
        User user = TestDataFactory.validUser();
        user.setName(null);
        assertValidationError(userClient.createUser(user), "name");
    }

    /**
     * Test: POST a user with gender "unknown". Expected: 422 with field "gender" (only male/female are allowed).
     */
    @Test
    void shouldRejectInvalidGender() {
        User user = TestDataFactory.validUser();
        user.setGender("unknown");
        assertValidationError(userClient.createUser(user), "gender");
    }

    /**
     * Test: POST a user with a badly formatted email. Expected: 422 with field "email".
     */
    @Test
    void shouldRejectInvalidEmail() {
        User user = TestDataFactory.validUser();
        user.setEmail("not a correct email");
        assertValidationError(userClient.createUser(user), "email");
    }

    // ---------- Edge cases ----------

    /**
     * Test: POST a user whose name is an empty string (the key is sent, unlike the missing-name test).
     * Expected: 422 with field "name".
     */
    @Test
    void shouldRejectEmptyName() {
        User user = TestDataFactory.validUser();
        user.setName("");
        assertValidationError(userClient.createUser(user), "name");
    }

    /**
     * Test: POST a user whose name is exactly 200 characters, the documented maximum.
     * Expected: 201 and the full name is stored (boundary value: the limit itself is allowed).
     */
    @Test
    void shouldAcceptNameAtMaxLength() {
        User user = TestDataFactory.validUser();
        user.setName(TestDataFactory.nameOfLength(MAX_NAME_LENGTH));
        Response created = userClient.createUser(user);
        createdUserId = created.path("id");

        assertUserMatches(created, SC_CREATED, user);
    }

    /**
     * Test: POST a user whose name is 201 characters, one over the maximum.
     * Expected: 422 with field "name" (boundary value: limit + 1 is rejected).
     */
    @Test
    void shouldRejectNameOverMaxLength() {
        User user = TestDataFactory.validUser();
        user.setName(TestDataFactory.nameOfLength(MAX_NAME_LENGTH + 1));
        assertValidationError(userClient.createUser(user), "name");
    }

    /**
     * Test: POST a user with status "pending". Expected: 422 with field "status" (only active/inactive are allowed).
     */
    @Test
    void shouldRejectInvalidStatus() {
        User user = TestDataFactory.validUser();
        user.setStatus("pending");
        assertValidationError(userClient.createUser(user), "status");
    }

    /**
     * Test: PUT a user id that does not exist. Expected: 404, an update must not create a new user.
     */
    @Test
    void shouldReturn404WhenUpdatingUnknownUser() {
        userClient.updateUser(UNKNOWN_ID, TestDataFactory.validUser()).then().statusCode(SC_NOT_FOUND);
    }

    /**
     * Test: DELETE a user id that does not exist. Expected: 404.
     */
    @Test
    void shouldReturn404WhenDeletingUnknownUser() {
        userClient.deleteUser(UNKNOWN_ID).then().statusCode(SC_NOT_FOUND);
    }

    /**
     * Test: create a user, then try to DELETE it with an invalid token. Expected: 401, and a GET with the
     * valid token still returns the user, so the rejected request really changed nothing.
     */
    @Test
    void shouldRejectDeleteWithInvalidToken() {
        Response created = userClient.createUser(TestDataFactory.validUser());
        created.then().statusCode(SC_CREATED);
        createdUserId = created.path("id");

        new UserClient("invalid-token").deleteUser(createdUserId).then().statusCode(SC_UNAUTHORIZED);
        userClient.getUserById(createdUserId).then().statusCode(SC_OK);
    }

}

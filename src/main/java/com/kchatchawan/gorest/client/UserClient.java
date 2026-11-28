package com.kchatchawan.gorest.client;

import static io.restassured.RestAssured.given;

import com.kchatchawan.gorest.constants.Endpoints;
import com.kchatchawan.gorest.model.User;

import io.github.cdimascio.dotenv.Dotenv;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;

/**
 * API client for the GoRest /users endpoint. This is the only class that sends HTTP requests.
 * Every method returns the raw {@link Response} and does not assert, so each test decides
 * which status is correct (for example 201 for a valid user, 422 for an invalid one).
 */
public class UserClient {

    private final String token;

    /** Creates a client that uses the token from .env or the GOREST_API_TOKEN environment variable. */
    public UserClient() {
        this(loadToken());
    }

    /** Creates a client with the given token. Used by the 401 test to send an invalid token. */
    public UserClient(String token) {
        this.token = token;
    }

    // Reads GOREST_API_TOKEN from .env, falling back to a system environment variable (e.g. in CI).
    private static String loadToken() {
        String token = Dotenv.configure().ignoreIfMissing().load().get("GOREST_API_TOKEN");
        if (token == null || token.isBlank()) {
            throw new IllegalStateException(
                    "GOREST_API_TOKEN is not set. Copy .env.example to .env and add your GoRest token.");
        }
        return token;
    }

    // Shared request setup: base URI, Bearer token, JSON content type, and logging only when a check fails.
    private RequestSpecification request() {
        return given().log().ifValidationFails()
                .baseUri(Endpoints.BASE_URI)
                .header("Authorization", "Bearer " + token)
                .contentType(ContentType.JSON);
    }

    /** POST /users: creates a user. */
    public Response createUser(User user) {
        return request().body(user).when().post(Endpoints.USERS);
    }

    /** GET /users: returns the list of users. */
    public Response getUsers() {
        return request().when().get(Endpoints.USERS);
    }

    /** GET /users/{id}: returns one user. */
    public Response getUserById(int id) {
        return request().when().get(Endpoints.USERS + "/{id}", id);
    }

    /** PUT /users/{id}: replaces the user's data. */
    public Response updateUser(int id, User user) {
        return request().body(user).when().put(Endpoints.USERS + "/{id}", id);
    }

    /** DELETE /users/{id}: deletes the user. */
    public Response deleteUser(int id) {
        return request().when().delete(Endpoints.USERS + "/{id}", id);
    }
}
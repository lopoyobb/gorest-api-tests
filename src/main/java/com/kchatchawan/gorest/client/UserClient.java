package com.kchatchawan.gorest.client;

import static io.restassured.RestAssured.given;

import com.kchatchawan.gorest.constants.Endpoints;
import com.kchatchawan.gorest.model.User;

import io.github.cdimascio.dotenv.Dotenv;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;

public class UserClient {

    private static final String BASE_URI = "https://gorest.co.in/public/v2";
    private final String token;

    public UserClient() {
        this(loadToken());
    }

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

    private RequestSpecification request() {
        return given().log().ifValidationFails()
                .baseUri(BASE_URI)
                .header("Authorization", "Bearer " + token)
                .contentType(ContentType.JSON);
    }

    public Response createUser(User user) {
        return request().body(user).when().post(Endpoints.USERS);
    }

    public Response getUsers() {
        return request().when().get(Endpoints.USERS);
    }

    public Response getUserById(int id) {
        return request().when().get(Endpoints.USERS + "/{id}", id);
    }

    public Response updateUser(int id, User user) {
        return request().body(user).when().put(Endpoints.USERS + "/{id}", id);
    }

    public Response deleteUser(int id) {
        return request().when().delete(Endpoints.USERS + "/{id}", id);
    }
}
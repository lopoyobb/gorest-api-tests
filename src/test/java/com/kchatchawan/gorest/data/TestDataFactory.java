package com.kchatchawan.gorest.data;

import com.kchatchawan.gorest.model.User;
import java.util.UUID;

/**
 * Builds test data. Only the email is random, because GoRest requires unique emails;
 * the other fields are fixed so results are easy to reproduce.
 */
public final class TestDataFactory {

    private TestDataFactory() {
    }

    /** Returns a random email such as user1a2b3c4d@test.com. */
    public static String uniqueEmail() {
        return "user" + UUID.randomUUID().toString().substring(0, 8) + "@test.com";
    }

    /** Returns a name of exactly the given length, for boundary tests on the name limit. */
    public static String nameOfLength(int length) {
        return "a".repeat(length);
    }

    /** Returns a user that passes all GoRest validation. Negative tests change one field of it. */
    public static User validUser() {
        User user = new User();
        user.setName("UserTester");
        user.setEmail(uniqueEmail());
        user.setGender("male");
        user.setStatus("active");
        return user;
    }
}

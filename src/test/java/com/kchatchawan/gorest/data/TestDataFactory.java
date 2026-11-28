package com.kchatchawan.gorest.data;

import com.kchatchawan.gorest.model.User;
import java.util.UUID;

public final class TestDataFactory {

    private TestDataFactory() {
    }

    public static String uniqueEmail() {
        return "user" + UUID.randomUUID().toString().substring(0, 8) + "@test.com";
    }

    public static User validUser() {
        User user = new User();
        user.setName("UserTester");
        user.setEmail(uniqueEmail());
        user.setGender("male");
        user.setStatus("active");
        return user;
    }
}

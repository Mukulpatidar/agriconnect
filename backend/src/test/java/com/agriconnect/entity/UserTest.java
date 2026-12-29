package com.agriconnect.entity;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class UserTest {
    @Test
    void defaultsMissingBusinessNameToDisplayNameBeforePersistence() {
        User user = new User();
        user.setName("Demo Farmer");

        user.prePersist();

        assertEquals("Demo Farmer", user.getBusinessName());
    }
}

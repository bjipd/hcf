
package com.example.webhook.security;

import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertFalse;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;

@SpringBootTest
class PasswordEncoderConfigTest {

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    void shouldEncodePassword() {

        String rawPassword = "Peter123";

        String hashedPassword = passwordEncoder.encode(rawPassword);

        assertNotEquals(rawPassword, hashedPassword);
    }

    @Test
    void shouldMatchCorrectPassword() {

        String rawPassword = "Peter123";

        String hashedPassword = passwordEncoder.encode(rawPassword);

        assertTrue(
            passwordEncoder.matches(rawPassword, hashedPassword)
        );
    }

    @Test
    void shouldRejectIncorrectPassword() {

        String rawPassword = "Peter123";

        String hashedPassword = passwordEncoder.encode(rawPassword);

        assertFalse(
            passwordEncoder.matches("WrongPassword", hashedPassword)
        );
    }
}

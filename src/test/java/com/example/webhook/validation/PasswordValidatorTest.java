
package com.example.webhook.validation;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class PasswordValidatorTest {

    private PasswordValidator passwordValidator;

    @BeforeEach
    void setUp() {
        passwordValidator = new PasswordValidator();
    }

    @Test
    void shouldAcceptPasswordWithEightBytes() {

        assertTrue(passwordValidator.isValid("12345678", null));
    }

    @Test
    void shouldRejectPasswordWithLessThanEightBytes() {

        assertFalse(passwordValidator.isValid("1234567", null));
    }

    @Test
    void shouldAcceptPasswordWithSeventyTwoBytes() {

        String password = "a".repeat(72);

        assertTrue(passwordValidator.isValid(password, null));
    }

    @Test
    void shouldRejectPasswordWithMoreThanSeventyTwoBytes() {

        String password = "a".repeat(73);

        assertFalse(passwordValidator.isValid(password, null));
    }

    @Test
    void shouldValidateUtf8ByteLengthRatherThanCharacterCount() {

        // Each character uses 3 UTF-8 bytes.
        String password = "界".repeat(24);

        assertTrue(passwordValidator.isValid(password, null));

        String oversizedPassword = "界".repeat(25);

        assertFalse(passwordValidator.isValid(oversizedPassword, null));
    }

    @Test
    void shouldAllowNullBecauseNotBlankHandlesNull() {

        assertTrue(passwordValidator.isValid(null, null));
    }
}

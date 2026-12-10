package com.example.webhook.security;

import org.junit.jupiter.api.Test;

import java.security.GeneralSecurityException;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HmacServiceTest {

    @Test
    void shouldGenerateCorrectHmacSignature() throws GeneralSecurityException {

        // Arrange
        HmacService hmacService = new HmacService();

        String message = "Hello webhook";
        String secret = "my-test-secret";

        String expectedSignature =
                "dd59b2142583c0f5ef6a4fa34208cac4bf64568b1cbb6edb3fd8a78497f147ca";

        // Act
        String actualSignature =
                hmacService.generateSignature(message, secret);

        // Assert
        assertEquals(expectedSignature, actualSignature);
    }

    @Test
void shouldVerifyValidSignature() throws GeneralSecurityException {

    // Arrange
    HmacService hmacService = new HmacService();

    String message = "Hello webhook";
    String secret = "my-test-secret";

    String signature = hmacService.generateSignature(message, secret);

    // Act
    boolean result = hmacService.verifySignature(
            message,
            secret,
            signature
    );

    // Assert
    assertTrue(result);
}

    @Test
void shouldRejectInvalidSignature() throws GeneralSecurityException {

    // Arrange
    HmacService hmacService = new HmacService();

    String message = "Hello webhook";
    String secret = "my-test-secret";

    String invalidSignature = "invalid-signature";

    // Act
    boolean result = hmacService.verifySignature(
            message,
            secret,
            invalidSignature
    );

    // Assert
    assertFalse(result);
}
    @Test
void shouldGenerateSameSignatureForStringAndByteArray()
        throws GeneralSecurityException {

    // Arrange
    HmacService hmacService = new HmacService();

    String payload = "Hello webhook";
    String secret = "my-test-secret";

    byte[] payloadBytes = payload.getBytes(StandardCharsets.UTF_8);

    // Act
    String stringSignature =
            hmacService.generateSignature(payload, secret);

    String byteSignature =
            hmacService.generateSignature(payloadBytes, secret);

    // Assert
    assertEquals(stringSignature, byteSignature);
}
}
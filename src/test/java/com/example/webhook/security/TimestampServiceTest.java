
package com.example.webhook.security;

import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TimestampServiceTest {

    private final TimestampService timestampService = new TimestampService();

    @Test
    void shouldAcceptCurrentTimestamp() {

        String timestamp = String.valueOf(
                Instant.now().getEpochSecond()
        );

        assertTrue(timestampService.isTimestampValid(timestamp));
    }

    @Test
    void shouldRejectOldTimestamp() {

        String timestamp = String.valueOf(
                Instant.now().getEpochSecond() - 600
        );

        assertFalse(timestampService.isTimestampValid(timestamp));
    }

    @Test
    void shouldRejectFutureTimestamp() {

        String timestamp = String.valueOf(
                Instant.now().getEpochSecond() + 600
        );

        assertFalse(timestampService.isTimestampValid(timestamp));
    }

    @Test
    void shouldRejectInvalidTimestamp() {

        String timestamp = "not-a-timestamp";

        assertFalse(timestampService.isTimestampValid(timestamp));
    }
}

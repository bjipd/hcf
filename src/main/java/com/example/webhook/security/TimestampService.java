
package com.example.webhook.security;

import java.time.Instant;

import org.springframework.stereotype.Service;

@Service
public class TimestampService {

    private static final long MAX_TIMESTAMP_DIFFERENCE_SECONDS = 300;

    public boolean isTimestampValid(String timestamp) {

        try {
            // Convert the received timestamp into a long.
            long receivedTimestamp = Long.parseLong(timestamp);

            // Get the current Unix timestamp in seconds.
            long currentTimestamp = Instant.now().getEpochSecond();

            // Calculate the difference between the two timestamps.
            long difference = Math.abs(currentTimestamp - receivedTimestamp);

            // Accept timestamps within the 5-minute window.
            return difference <= MAX_TIMESTAMP_DIFFERENCE_SECONDS;

        } catch (NumberFormatException exception) {
            // Reject timestamps that are not valid numbers.
            return false;
        }
    }
}

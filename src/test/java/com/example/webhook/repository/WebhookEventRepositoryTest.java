
package com.example.webhook.repository;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import com.example.webhook.model.WebhookEvent;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties = "webhook.secret=test-secret")
class WebhookEventRepositoryTest {

    @Autowired
    private WebhookEventRepository webhookEventRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    /**
     * Inserts a test webhook event directly into the database.
     * Returns its local database UUID.
     */
    private UUID insertTestWebhookEvent() {

        String sql = """
            INSERT INTO webhook_events (
                id,
                provider,
                event_id,
                event_type,
                payload,
                timestamp,
                signature_verified,
                status,
                received_at,
                processed_at,
                failure_reason
            )
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            """;

        UUID webhookEventId = UUID.randomUUID();
        String eventId = "evt_repository_test_" + UUID.randomUUID();

        long currentTime = Instant.now().getEpochSecond();

        byte[] payload =
                "{\"event\":\"charge.success\"}"
                        .getBytes(StandardCharsets.UTF_8);

        jdbcTemplate.update(
                sql,
                webhookEventId.toString(),
                "PAYSTACK",
                eventId,
                "charge.success",
                payload,
                currentTime,
                1,
                "RECEIVED",
                currentTime,
                null,
                null
        );

        return webhookEventId;
    }

    @Test
    void shouldFindWebhookEventById() {

        // Arrange: Insert a webhook event.
        UUID webhookEventId = insertTestWebhookEvent();

        // Act: Retrieve the event using its UUID.
        var result = webhookEventRepository.findById(webhookEventId);

        // Assert: Verify that the event was found.
        assertTrue(result.isPresent());

        WebhookEvent event = result.orElseThrow();

        assertEquals(webhookEventId, event.id());
        assertEquals("PAYSTACK", event.provider());
        assertEquals("charge.success", event.eventType());
        assertEquals("RECEIVED", event.status());
        assertNull(event.processedAt());
    }

    @Test
    void shouldReturnEmptyWhenWebhookEventDoesNotExist() {

        // Arrange: Generate an ID that does not exist.
        UUID unknownId = UUID.randomUUID();

        // Act: Search for the event.
        var result = webhookEventRepository.findById(unknownId);

        // Assert: No event should be returned.
        assertTrue(result.isEmpty());
    }

    @Test
    void shouldPreserveNullProcessedAt() {

        // Arrange: Insert an event whose processed_at is NULL.
        UUID webhookEventId = insertTestWebhookEvent();

        // Act: Retrieve the event.
        WebhookEvent event = webhookEventRepository
                .findById(webhookEventId)
                .orElseThrow();

        // Assert: NULL in SQLite must remain null in Java.
        assertNull(event.processedAt());
    }
}

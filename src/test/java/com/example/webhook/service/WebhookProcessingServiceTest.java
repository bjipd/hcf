
package com.example.webhook.service;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import com.example.webhook.repository.WebhookEventRepository;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties = "webhook.secret=test-secret")
class WebhookProcessingServiceTest {

    @Autowired
    private WebhookProcessingService webhookProcessingService;

    @Autowired
    private WebhookEventRepository webhookEventRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private UUID insertTestWebhookEvent() {
        String sql = """
            INSERT INTO webhook_events (
                id, provider, event_id, event_type, payload, timestamp,
                signature_verified, status, received_at, processed_at,
                failure_reason
            )
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            """;

        UUID webhookEventId = UUID.randomUUID();
        String eventId = "evt_processing_test_" + UUID.randomUUID();
        long currentTime = Instant.now().getEpochSecond();

        byte[] payload = "{\"event\":\"charge.success\"}"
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
    void shouldSuccessfullyProcessReceivedEvent() {
        UUID webhookEventId = insertTestWebhookEvent();

        boolean result = webhookProcessingService.processEvent(webhookEventId);

        assertTrue(result);

        var event = webhookEventRepository
            .findById(webhookEventId)
            .orElseThrow();

        assertEquals("PROCESSED", event.status());
        assertNotNull(event.processedAt());
    }

    @Test
    void shouldNotProcessAlreadyProcessedEventAgain() {
        UUID webhookEventId = insertTestWebhookEvent();

        boolean firstResult = webhookProcessingService
            .processEvent(webhookEventId);

        boolean secondResult = webhookProcessingService
            .processEvent(webhookEventId);

        assertTrue(firstResult);
        assertFalse(secondResult);

        var event = webhookEventRepository
            .findById(webhookEventId)
            .orElseThrow();

        assertEquals("PROCESSED", event.status());
    }

    @Test
    void shouldThrowExceptionWhenEventDoesNotExist() {
        UUID unknownId = UUID.randomUUID();

        assertThrows(
            IllegalArgumentException.class,
            () -> webhookProcessingService.processEvent(unknownId)
        );
    }
}

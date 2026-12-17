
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

    private UUID insertTestWebhookEvent() {
        String sql = """
            INSERT INTO webhook_events (
                id, provider, event_id, event_type, payload, timestamp,
                signature_verified, status, received_at, processed_at, failure_reason
            )
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            """;

        UUID webhookEventId = UUID.randomUUID();
        String eventId = "evt_repository_test_" + UUID.randomUUID();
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
    void shouldFindWebhookEventById() {
        UUID webhookEventId = insertTestWebhookEvent();

        var result = webhookEventRepository.findById(webhookEventId);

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
        UUID unknownId = UUID.randomUUID();

        var result = webhookEventRepository.findById(unknownId);

        assertTrue(result.isEmpty());
    }

    @Test
    void shouldPreserveNullProcessedAt() {
        UUID webhookEventId = insertTestWebhookEvent();

        WebhookEvent event = webhookEventRepository
            .findById(webhookEventId)
            .orElseThrow();

        assertNull(event.processedAt());
    }

    @Test
    void shouldMarkReceivedEventAsProcessing() {
        UUID webhookEventId = insertTestWebhookEvent();

        int rowsAffected = webhookEventRepository
            .markAsProcessing(webhookEventId);

        assertEquals(1, rowsAffected);

        String status = jdbcTemplate.queryForObject(
            "SELECT status FROM webhook_events WHERE id = ?",
            String.class,
            webhookEventId.toString()
        );

        assertEquals("PROCESSING", status);
    }

    @Test
    void shouldNotClaimAlreadyProcessedEvent() {
        UUID webhookEventId = insertTestWebhookEvent();

        jdbcTemplate.update(
            "UPDATE webhook_events SET status = 'PROCESSED' WHERE id = ?",
            webhookEventId.toString()
        );

        int rowsAffected = webhookEventRepository
            .markAsProcessing(webhookEventId);

        assertEquals(0, rowsAffected);
    }

    @Test
    void shouldReturnZeroWhenClaimingNonexistentEvent() {
        UUID unknownId = UUID.randomUUID();

        int rowsAffected = webhookEventRepository
            .markAsProcessing(unknownId);

        assertEquals(0, rowsAffected);
    }
}

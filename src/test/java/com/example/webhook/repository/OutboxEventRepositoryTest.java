
package com.example.webhook.repository;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties = "webhook.secret=test-secret")
class OutboxEventRepositoryTest {

    @Autowired
    private OutboxEventRepository outboxEventRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private String insertTestData() {

        String webhookSql = """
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

        String outboxSql = """
            INSERT INTO outbox_events (
                id,
                webhook_event_id,
                status,
                attempts,
                created_at,
                published_at,
                next_attempt_at,
                last_error
            )
            VALUES (?, ?, ?, ?, ?, ?, ?, ?)
            """;

        String webhookId = UUID.randomUUID().toString();
        String outboxId = UUID.randomUUID().toString();
        String eventId = "evt_repository_test_" + UUID.randomUUID();

        long currentTime = Instant.now().getEpochSecond();

        jdbcTemplate.update(
            webhookSql,
            webhookId,
            "PAYSTACK",
            eventId,
            "charge.success",
            "{\"event\":\"charge.success\"}".getBytes(StandardCharsets.UTF_8),
            currentTime,
            1,
            "RECEIVED",
            currentTime,
            null,
            null
        );

        jdbcTemplate.update(
            outboxSql,
            outboxId,
            webhookId,
            "PENDING",
            0,
            currentTime,
            null,
            null,
            null
        );

        return eventId;
    }

    /**
     * Finds the outbox record belonging to a particular webhook event.
     */
    private UUID findOutboxEventId(String eventId) {

        String sql = """
            SELECT o.id
            FROM outbox_events o
            JOIN webhook_events w ON o.webhook_event_id = w.id
            WHERE w.event_id = ?
            """;

        String outboxId = jdbcTemplate.queryForObject(
            sql,
            String.class,
            eventId
        );

        return UUID.fromString(outboxId);
    }

    @Test
    void shouldFindPendingOutboxEvents() {

        // Arrange: Insert a webhook event and its outbox record.
        String eventId = insertTestData();

        // Act: Retrieve pending events.
        var pendingEvents = outboxEventRepository.findPendingEvents(
            Instant.now().getEpochSecond(),
            10000
        );

        // Assert: Verify that pending events were retrieved.
        assertFalse(pendingEvents.isEmpty());

        var testEvent = pendingEvents.stream()
            .filter(pendingEvent ->
                pendingEvent.webhookEvent().eventId().equals(eventId)
            )
            .findFirst()
            .orElseThrow(() ->
                new AssertionError("The inserted webhook event should be found")
            );

        assertEquals("PENDING", testEvent.outboxEvent().status());
    }

    @Test
    void shouldMarkEventAsPublishing() {

        String eventId = insertTestData();
        UUID outboxEventId = findOutboxEventId(eventId);

        // Act: Change the outbox status to PUBLISHING.
        boolean updated =
            outboxEventRepository.markAsPublishing(outboxEventId);

        assertTrue(updated);

        String status = jdbcTemplate.queryForObject(
            "SELECT status FROM outbox_events WHERE id = ?",
            String.class,
            outboxEventId.toString()
        );

        assertEquals("PUBLISHING", status);

        // Verify that next_attempt_at was cleared.
        Long nextAttemptAt = jdbcTemplate.queryForObject(
            "SELECT next_attempt_at FROM outbox_events WHERE id = ?",
            Long.class,
            outboxEventId.toString()
        );

        assertNull(nextAttemptAt);
    }

    @Test
    void shouldMarkEventAsPublished() {

        String eventId = insertTestData();
        UUID outboxEventId = findOutboxEventId(eventId);

        // Claim the event before marking it as published.
        assertTrue(
            outboxEventRepository.markAsPublishing(outboxEventId)
        );

        // Act: Mark the event as published.
        boolean updated =
            outboxEventRepository.markAsPublished(outboxEventId);

        assertTrue(updated);

        String status = jdbcTemplate.queryForObject(
            "SELECT status FROM outbox_events WHERE id = ?",
            String.class,
            outboxEventId.toString()
        );

        assertEquals("PUBLISHED", status);

        Long publishedAt = jdbcTemplate.queryForObject(
            "SELECT published_at FROM outbox_events WHERE id = ?",
            Long.class,
            outboxEventId.toString()
        );

        assertNotNull(publishedAt);

        String lastError = jdbcTemplate.queryForObject(
            "SELECT last_error FROM outbox_events WHERE id = ?",
            String.class,
            outboxEventId.toString()
        );

        assertNull(lastError);
    }

    @Test
    void shouldMarkEventAsFailed() {

        String eventId = insertTestData();
        UUID outboxEventId = findOutboxEventId(eventId);

        // Claim the event before marking it as failed.
        assertTrue(
            outboxEventRepository.markAsPublishing(outboxEventId)
        );

        int attempts = 1;
        long nextAttemptAt = Instant.now().getEpochSecond() + 5;
        String lastError = "RabbitMQ connection failed";

        // Act: Mark the event as failed.
        boolean updated = outboxEventRepository.markAsFailed(
            outboxEventId,
            attempts,
            nextAttemptAt,
            lastError
        );

        assertTrue(updated);

        String status = jdbcTemplate.queryForObject(
            "SELECT status FROM outbox_events WHERE id = ?",
            String.class,
            outboxEventId.toString()
        );

        assertEquals("FAILED", status);

        Integer actualAttempts = jdbcTemplate.queryForObject(
            "SELECT attempts FROM outbox_events WHERE id = ?",
            Integer.class,
            outboxEventId.toString()
        );

        assertEquals(attempts, actualAttempts);

        Long actualNextAttemptAt = jdbcTemplate.queryForObject(
            "SELECT next_attempt_at FROM outbox_events WHERE id = ?",
            Long.class,
            outboxEventId.toString()
        );

        assertEquals(nextAttemptAt, actualNextAttemptAt);

        String actualLastError = jdbcTemplate.queryForObject(
            "SELECT last_error FROM outbox_events WHERE id = ?",
            String.class,
            outboxEventId.toString()
        );

        assertEquals(lastError, actualLastError);
    }

    @Test
    void shouldOnlyFindFailedEventsWhoseRetryTimeHasArrived() {

        String eventId = insertTestData();
        UUID outboxEventId = findOutboxEventId(eventId);

        // Claim the event before marking it as failed.
        assertTrue(
            outboxEventRepository.markAsPublishing(outboxEventId)
        );

        int attempts = 1;
        long futureRetryTime = Instant.now().getEpochSecond() + 3600;

        assertTrue(
            outboxEventRepository.markAsFailed(
                outboxEventId,
                attempts,
                futureRetryTime,
                "RabbitMQ connection failed"
            )
        );

        // Act 1: Search before the retry time.
        long currentTime = Instant.now().getEpochSecond();

        var eventsBeforeRetry = outboxEventRepository.findPendingEvents(
            currentTime,
            10000
        );

        assertFalse(
            eventsBeforeRetry.stream()
                .anyMatch(pendingEvent ->
                    pendingEvent.webhookEvent().eventId().equals(eventId)
                ),
            "An event must not be returned before its retry time"
        );

        // Act 2: Search after the retry time.
        var eventsAfterRetry = outboxEventRepository.findPendingEvents(
            futureRetryTime + 1,
            10000
        );

        assertTrue(
            eventsAfterRetry.stream()
                .anyMatch(pendingEvent ->
                    pendingEvent.webhookEvent().eventId().equals(eventId)
                ),
            "An event should be returned once its retry time has arrived"
        );
    }

    @Test
    void shouldExcludeEventsThatReachedMaximumAttempts() {

        // Arrange: Insert a webhook event and its outbox record.
        String eventId = insertTestData();
        UUID outboxEventId = findOutboxEventId(eventId);

        // Claim the event.
        assertTrue(
            outboxEventRepository.markAsPublishing(outboxEventId)
        );

        // Simulate an event that has reached the maximum of 5 attempts.
        int attempts = 5;
        long nextAttemptAt = Instant.now().getEpochSecond() - 10;

        assertTrue(
            outboxEventRepository.markAsFailed(
                outboxEventId,
                attempts,
                nextAttemptAt,
                "Maximum retry attempts reached"
            )
        );

        // Act: Search for eligible events.
        var pendingEvents = outboxEventRepository.findPendingEvents(
            Instant.now().getEpochSecond(),
            10000
        );

        // Assert: The event must not be returned.
        assertFalse(
            pendingEvents.stream()
                .anyMatch(pendingEvent ->
                    pendingEvent.webhookEvent().eventId().equals(eventId)
                ),
            "An event with 5 attempts must not be automatically retried"
        );
    }
}

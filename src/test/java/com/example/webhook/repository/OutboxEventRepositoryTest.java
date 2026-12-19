
package com.example.webhook.repository;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import com.example.webhook.model.PendingOutboxEvent;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties = "webhook.secret=test-secret")
class OutboxEventRepositoryTest {

    @Autowired
    private OutboxEventRepository outboxEventRepository;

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
        String eventId = "evt_outbox_test_" + UUID.randomUUID();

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

    /**
     * Inserts an outbox event linked to a webhook event.
     * Allows individual tests to control its status and retry information.
     */
    private UUID insertTestOutboxEvent(
            String status,
            int attempts,
            Long nextAttemptAt,
            Long leaseUntil) {

        String sql = """
            INSERT INTO outbox_events (
                id,
                webhook_event_id,
                status,
                attempts,
                created_at,
                published_at,
                next_attempt_at,
                lease_until,
                last_error
            )
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
            """;

        UUID outboxEventId = UUID.randomUUID();
        UUID webhookEventId = insertTestWebhookEvent();

        long currentTime = Instant.now().getEpochSecond();

        jdbcTemplate.update(
            sql,
            outboxEventId.toString(),
            webhookEventId.toString(),
            status,
            attempts,
            currentTime,
            null,
            nextAttemptAt,
            leaseUntil,
            null
        );

        return outboxEventId;
    }

    /**
     * Checks whether a particular outbox event appears in the
     * list returned by findPendingEvents().
     */
    private boolean containsOutboxEvent(
            List<PendingOutboxEvent> events,
            UUID outboxEventId) {

        return events.stream()
            .anyMatch(event ->
                event.outboxEvent().id().equals(outboxEventId));
    }

    @Test
    void shouldFindPendingOutboxEvents() {

        // Arrange: Create a PENDING outbox event.
        UUID outboxEventId = insertTestOutboxEvent(
            "PENDING", 0, null, null
        );

        long currentTime = Instant.now().getEpochSecond();

        // Act: Retrieve pending events.
        List<PendingOutboxEvent> events =
            outboxEventRepository.findPendingEvents(currentTime, 1000);

        // Assert: Our event should be included.
        assertTrue(containsOutboxEvent(events, outboxEventId));
    }

    @Test
    void shouldMarkEventAsPublishing() {

        // Arrange: Create a PENDING event.
        UUID outboxEventId = insertTestOutboxEvent(
            "PENDING", 0, null, null
        );

        long currentTime = Instant.now().getEpochSecond();
        long leaseUntil = currentTime + 60;

        // Act: Claim the event for publication.
        Integer claimedAttempt = outboxEventRepository.markAsPublishing(
            outboxEventId,
            currentTime,
            leaseUntil
        );

        // Assert: The database should return the first attempt number.
        assertEquals(1, claimedAttempt);

        String status = jdbcTemplate.queryForObject(
            "SELECT status FROM outbox_events WHERE id = ?",
            String.class,
            outboxEventId.toString()
        );

        Long savedLease = jdbcTemplate.queryForObject(
            "SELECT lease_until FROM outbox_events WHERE id = ?",
            Long.class,
            outboxEventId.toString()
        );

        Integer savedAttempts = jdbcTemplate.queryForObject(
            "SELECT attempts FROM outbox_events WHERE id = ?",
            Integer.class,
            outboxEventId.toString()
        );

        assertEquals("PUBLISHING", status);
        assertEquals(leaseUntil, savedLease);
        assertEquals(1, savedAttempts);
    }

    @Test
    void shouldMarkEventAsPublished() {

        // Arrange: Create an event already claimed for publication.
        UUID outboxEventId = insertTestOutboxEvent(
            "PUBLISHING", 0, null,
            Instant.now().getEpochSecond() + 60
        );

        // Act: Mark the event as published.
        boolean updated =
            outboxEventRepository.markAsPublished(outboxEventId);

        // Assert: The event should be PUBLISHED.
        assertTrue(updated);

        String status = jdbcTemplate.queryForObject(
            "SELECT status FROM outbox_events WHERE id = ?",
            String.class,
            outboxEventId.toString()
        );

        Long leaseUntil = jdbcTemplate.queryForObject(
            "SELECT lease_until FROM outbox_events WHERE id = ?",
            Long.class,
            outboxEventId.toString()
        );

        Long lastErrorCount = jdbcTemplate.queryForObject(
            """
            SELECT COUNT(*)
            FROM outbox_events
            WHERE id = ?
            AND last_error IS NOT NULL
            """,
            Long.class,
            outboxEventId.toString()
        );

        assertEquals("PUBLISHED", status);
        assertNull(leaseUntil);
        assertEquals(0L, lastErrorCount);
    }

    @Test
    void shouldMarkEventAsFailed() {

        // Arrange: Create a PENDING event.
        UUID outboxEventId = insertTestOutboxEvent(
            "PENDING", 0, null, null
        );

        long currentTime = Instant.now().getEpochSecond();
        long leaseUntil = currentTime + 60;

        // First claim the event.
        Integer claimedAttempt = outboxEventRepository.markAsPublishing(
            outboxEventId,
            currentTime,
            leaseUntil
        );

        assertEquals(1, claimedAttempt);

        long nextAttemptAt = Instant.now().getEpochSecond() + 5;
        String errorMessage = "RabbitMQ publication failed";

        // Act: Mark the event as failed.
        boolean updated = outboxEventRepository.markAsFailed(
            outboxEventId,
            nextAttemptAt,
            errorMessage
        );

        // Assert: Verify its failure information.
        assertTrue(updated);

        String status = jdbcTemplate.queryForObject(
            "SELECT status FROM outbox_events WHERE id = ?",
            String.class,
            outboxEventId.toString()
        );

        Integer savedAttempts = jdbcTemplate.queryForObject(
            "SELECT attempts FROM outbox_events WHERE id = ?",
            Integer.class,
            outboxEventId.toString()
        );

        Long savedNextAttemptAt = jdbcTemplate.queryForObject(
            "SELECT next_attempt_at FROM outbox_events WHERE id = ?",
            Long.class,
            outboxEventId.toString()
        );

        Long savedLease = jdbcTemplate.queryForObject(
            "SELECT lease_until FROM outbox_events WHERE id = ?",
            Long.class,
            outboxEventId.toString()
        );

        String savedError = jdbcTemplate.queryForObject(
            "SELECT last_error FROM outbox_events WHERE id = ?",
            String.class,
            outboxEventId.toString()
        );

        assertEquals("FAILED", status);

        // The attempt count must remain 1.
        // markAsPublishing() already incremented it.
        assertEquals(1, savedAttempts);

        assertEquals(nextAttemptAt, savedNextAttemptAt);
        assertNull(savedLease);
        assertEquals(errorMessage, savedError);
    }

    @Test
    void shouldOnlyFindFailedEventsWhoseRetryTimeHasArrived() {

        // Arrange: Create one due event and one event not yet due.
        long currentTime = Instant.now().getEpochSecond();

        UUID dueEventId = insertTestOutboxEvent(
            "FAILED", 1, currentTime - 10, null
        );

        UUID futureEventId = insertTestOutboxEvent(
            "FAILED", 1, currentTime + 300, null
        );

        // Act: Retrieve events that are ready for retry.
        List<PendingOutboxEvent> events =
            outboxEventRepository.findPendingEvents(currentTime, 1000);

        // Assert: Only the due event should be included.
        assertTrue(containsOutboxEvent(events, dueEventId));
        assertFalse(containsOutboxEvent(events, futureEventId));
    }

    @Test
    void shouldExcludeEventsThatReachedMaximumAttempts() {

        // Arrange: Create a PENDING event with five attempts.
        UUID outboxEventId = insertTestOutboxEvent(
            "PENDING", 5, null, null
        );

        long currentTime = Instant.now().getEpochSecond();

        // Act: Retrieve events ready for publication.
        List<PendingOutboxEvent> events =
            outboxEventRepository.findPendingEvents(currentTime, 1000);

        // Assert: The event must not be returned.
        assertFalse(containsOutboxEvent(events, outboxEventId));
    }

    @Test
    void shouldRecoverPublishingEventWhoseLeaseHasExpired() {

        // Arrange: Create a PUBLISHING event with an expired lease.
        long currentTime = Instant.now().getEpochSecond();

        UUID outboxEventId = insertTestOutboxEvent(
            "PUBLISHING", 0, null, currentTime - 10
        );

        // Act: Find events eligible for recovery.
        List<PendingOutboxEvent> events =
            outboxEventRepository.findPendingEvents(currentTime, 1000);

        // Assert: The expired event should be found.
        assertTrue(containsOutboxEvent(events, outboxEventId));

        // Act: Claim the expired event again.
        long newLeaseUntil = currentTime + 60;

        Integer claimedAttempt = outboxEventRepository.markAsPublishing(
            outboxEventId,
            currentTime,
            newLeaseUntil
        );

        // Assert: The event should successfully be reclaimed.
        assertEquals(1, claimedAttempt);

        Long savedLease = jdbcTemplate.queryForObject(
            "SELECT lease_until FROM outbox_events WHERE id = ?",
            Long.class,
            outboxEventId.toString()
        );

        Integer savedAttempts = jdbcTemplate.queryForObject(
            "SELECT attempts FROM outbox_events WHERE id = ?",
            Integer.class,
            outboxEventId.toString()
        );

        assertEquals(newLeaseUntil, savedLease);
        assertEquals(1, savedAttempts);
    }

    @Test
    void shouldNotRecoverPublishingEventWhoseLeaseHasNotExpired() {

        // Arrange: Create a PUBLISHING event with a future lease.
        long currentTime = Instant.now().getEpochSecond();
        long existingLeaseUntil = currentTime + 120;

        UUID outboxEventId = insertTestOutboxEvent(
            "PUBLISHING", 0, null, existingLeaseUntil
        );

        // Act: Find events eligible for recovery.
        List<PendingOutboxEvent> events =
            outboxEventRepository.findPendingEvents(currentTime, 1000);

        // Assert: The event should not be returned.
        assertFalse(containsOutboxEvent(events, outboxEventId));

        // Act: Attempt to claim the event before its lease expires.
        Integer claimedAttempt = outboxEventRepository.markAsPublishing(
            outboxEventId,
            currentTime,
            currentTime + 60
        );

        // Assert: The claim must fail.
        assertNull(claimedAttempt);
    }

    @Test
void shouldManuallyRetryExhaustedOutboxEvent() {

    // Arrange: Create an event that exhausted five attempts.
    long currentTime = Instant.now().getEpochSecond();

    UUID outboxEventId = insertTestOutboxEvent(
        "FAILED", 5, currentTime + 300, null
    );

    String previousError = "RabbitMQ connection refused";

    jdbcTemplate.update(
        "UPDATE outbox_events SET last_error = ? WHERE id = ?",
        previousError,
        outboxEventId.toString()
    );

    // Act: Manually retry the exhausted event.
    boolean retried = outboxEventRepository.retryExhaustedEvent(
        outboxEventId
    );

    // Assert: The retry operation should succeed.
    assertTrue(retried);

    String status = jdbcTemplate.queryForObject(
        "SELECT status FROM outbox_events WHERE id = ?",
        String.class,
        outboxEventId.toString()
    );

    Integer attempts = jdbcTemplate.queryForObject(
        "SELECT attempts FROM outbox_events WHERE id = ?",
        Integer.class,
        outboxEventId.toString()
    );

    Long nextAttemptAt = jdbcTemplate.queryForObject(
        "SELECT next_attempt_at FROM outbox_events WHERE id = ?",
        Long.class,
        outboxEventId.toString()
    );

    Long leaseUntil = jdbcTemplate.queryForObject(
        "SELECT lease_until FROM outbox_events WHERE id = ?",
        Long.class,
        outboxEventId.toString()
    );

    String lastError = jdbcTemplate.queryForObject(
        "SELECT last_error FROM outbox_events WHERE id = ?",
        String.class,
        outboxEventId.toString()
    );

    assertEquals("PENDING", status);
    assertEquals(0, attempts);
    assertNull(nextAttemptAt);
    assertNull(leaseUntil);
    assertNull(lastError);

    // Verify that the publisher can now find the event.
    List<PendingOutboxEvent> events =
        outboxEventRepository.findPendingEvents(currentTime, 1000);

    assertTrue(containsOutboxEvent(events, outboxEventId));
}

@Test
void shouldNotManuallyRetryEventThatHasNotExhaustedAttempts() {

    // Arrange: Create a FAILED event with only three attempts.
    long currentTime = Instant.now().getEpochSecond();

    UUID outboxEventId = insertTestOutboxEvent(
        "FAILED", 3, currentTime + 300, null
    );

    // Act: Attempt manual recovery.
    boolean retried = outboxEventRepository.retryExhaustedEvent(
        outboxEventId
    );

    // Assert: The operation should be rejected.
    assertFalse(retried);

    String status = jdbcTemplate.queryForObject(
        "SELECT status FROM outbox_events WHERE id = ?",
        String.class,
        outboxEventId.toString()
    );

    Integer attempts = jdbcTemplate.queryForObject(
        "SELECT attempts FROM outbox_events WHERE id = ?",
        Integer.class,
        outboxEventId.toString()
    );

    assertEquals("FAILED", status);
    assertEquals(3, attempts);
}
}

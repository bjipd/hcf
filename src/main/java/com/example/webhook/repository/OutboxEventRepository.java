
package com.example.webhook.repository;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import com.example.webhook.model.OutboxEvent;
import com.example.webhook.model.PendingOutboxEvent;
import com.example.webhook.model.WebhookEvent;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.UUID;
import java.time.Instant;

@Repository
public class OutboxEventRepository {

    private final JdbcTemplate jdbcTemplate;

    public OutboxEventRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public boolean save(OutboxEvent outboxEvent) {

        String sql = """
            INSERT INTO outbox_events (
                id, webhook_event_id, status, attempts, created_at,
                published_at, next_attempt_at, last_error
            )
            VALUES (?, ?, ?, ?, ?, ?, ?, ?)
            """;

        int rowsAffected = jdbcTemplate.update(
            sql,
            outboxEvent.id().toString(),
            outboxEvent.webhookEventId().toString(),
            outboxEvent.status(),
            outboxEvent.attempts(),
            outboxEvent.createdAt(),
            outboxEvent.publishedAt(),
            outboxEvent.nextAttemptAt(),
            outboxEvent.lastError()
        );

        return rowsAffected == 1;
    }

    public List<PendingOutboxEvent> findPendingEvents(
            long currentTime, int batchSize) {

        String sql = """
            SELECT
                o.id AS outbox_id,
                o.webhook_event_id,
                o.status AS outbox_status,
                o.attempts,
                o.created_at,
                o.published_at,
                o.next_attempt_at,
                o.last_error,

                w.id AS webhook_id,
                w.provider,
                w.event_id,
                w.event_type,
                w.payload,
                w.timestamp AS webhook_timestamp,
                w.signature_verified,
                w.status AS webhook_status,
                w.received_at,
                w.processed_at,
                w.failure_reason

            FROM outbox_events o
            JOIN webhook_events w ON o.webhook_event_id = w.id

            WHERE
                o.status IN ('PENDING', 'FAILED')
                AND o.attempts < 5
                AND (
                    o.next_attempt_at IS NULL
                    OR o.next_attempt_at <= ?
                )

            ORDER BY o.created_at ASC
            LIMIT ?
            """;

        return jdbcTemplate.query(
            sql,
            (resultSet, rowNum) -> {

                OutboxEvent outboxEvent = new OutboxEvent(
                    UUID.fromString(resultSet.getString("outbox_id")),
                    UUID.fromString(resultSet.getString("webhook_event_id")),
                    resultSet.getString("outbox_status"),
                    resultSet.getInt("attempts"),
                    resultSet.getLong("created_at"),
                    getNullableLong(resultSet, "published_at"),
                    getNullableLong(resultSet, "next_attempt_at"),
                    resultSet.getString("last_error")
                );

                WebhookEvent webhookEvent = new WebhookEvent(
                    UUID.fromString(resultSet.getString("webhook_id")),
                    resultSet.getString("provider"),
                    resultSet.getString("event_id"),
                    resultSet.getString("event_type"),
                    resultSet.getBytes("payload"),
                    resultSet.getLong("webhook_timestamp"),
                    resultSet.getBoolean("signature_verified"),
                    resultSet.getString("webhook_status"),
                    resultSet.getLong("received_at"),
                    getNullableLong(resultSet, "processed_at"),
                    resultSet.getString("failure_reason")
                );

                return new PendingOutboxEvent(
                    outboxEvent,
                    webhookEvent
                );
            },
            currentTime,
            batchSize
        );
    }

    public boolean markAsPublishing(UUID outboxEventId) {

        String sql = """
            UPDATE outbox_events
            SET status = 'PUBLISHING',
                next_attempt_at = NULL
            WHERE id = ?
            AND status IN ('PENDING', 'FAILED')
            """;

        int rowsAffected = jdbcTemplate.update(
            sql,
            outboxEventId.toString()
        );

        return rowsAffected == 1;
    }

    public boolean markAsPublished(UUID outboxEventId) {

        String sql = """
            UPDATE outbox_events
            SET status = 'PUBLISHED',
                published_at = ?,
                last_error = NULL
            WHERE id = ?
            AND status = 'PUBLISHING'
            """;

        int rowsAffected = jdbcTemplate.update(
            sql,
            Instant.now().getEpochSecond(),
            outboxEventId.toString()
        );

        return rowsAffected == 1;
    }

    public boolean markAsFailed(
            UUID outboxEventId,
            int attempts,
            long nextAttemptAt,
            String lastError) {

        String sql = """
            UPDATE outbox_events
            SET status = 'FAILED',
                attempts = ?,
                next_attempt_at = ?,
                last_error = ?
            WHERE id = ?
            AND status = 'PUBLISHING'
            """;

        int rowsAffected = jdbcTemplate.update(
            sql,
            attempts,
            nextAttemptAt,
            lastError,
            outboxEventId.toString()
        );

        return rowsAffected == 1;
    }

    /**
     * Retrieves a nullable SQLite integer as a Java Long.
     *
     * ResultSet.getLong() returns 0 when the database value is NULL.
     * ResultSet.wasNull() allows us to distinguish NULL from an actual 0.
     */
    private Long getNullableLong(
            ResultSet resultSet, String columnName) throws SQLException {

        long value = resultSet.getLong(columnName);

        if (resultSet.wasNull()) {
            return null;
        }

        return value;
    }
}

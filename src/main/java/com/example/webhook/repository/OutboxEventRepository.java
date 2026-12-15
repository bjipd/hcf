package com.example.webhook.repository;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import com.example.webhook.model.OutboxEvent;

@Repository
public class OutboxEventRepository {

    private final JdbcTemplate jdbcTemplate;

    public OutboxEventRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public boolean save(OutboxEvent outboxEvent) {

        String sql = """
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
}
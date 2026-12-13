package com.example.webhook.repository;

import java.time.Instant;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import com.example.webhook.model.WebhookEvent;

@Repository
public class WebhookEventRepository {

    private final JdbcTemplate jdbcTemplate;

    public WebhookEventRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public boolean save(WebhookEvent event){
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

        ON CONFLICT(provider, event_id) DO NOTHING
        """;

        int rowsAffected = jdbcTemplate.update(
            sql,
            event.id().toString(),
            event.provider(),
            event.eventId(),
            event.eventType(),
            event.payload(),
            event.timestamp(),
            event.signatureVerified() ? 1 : 0,
            event.status(),
            event.receivedAt(),
            event.processedAt(),
            event.failureReason()
        );
        return rowsAffected == 1;
    }

    public int updateStatus(String provider, String eventId, String status, String failureReason){
        String sql = """
        UPDATE webhook_events 
        SET status = ?,
        processed_at = CASE WHEN ? = 'PROCESSED' THEN ? ELSE processed_at END,
        failure_reason = ?
        WHERE provider =  ? 
        AND event_id = ? """;

        return jdbcTemplate.update(sql, status, status, Instant.now().getEpochSecond(), failureReason, provider, eventId);
    }
}
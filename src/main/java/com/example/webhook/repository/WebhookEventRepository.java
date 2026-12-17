package com.example.webhook.repository;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import java.sql.SQLException;
import java.sql.ResultSet;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import com.example.webhook.model.WebhookEvent;

@Repository
public class WebhookEventRepository {

    private final JdbcTemplate jdbcTemplate;

    public WebhookEventRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    //This method (save) saves the webhook data / payload to the database. 
    //It returns true if the insertion was successful, and false if the record already exists.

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

    //finding a webhook event using its ID 
    public Optional<WebhookEvent> findById(UUID webhookEventId){
        String sql = """ 
            SELECT 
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
            FROM webhook_events
            WHERE id = ?
        """;

            return jdbcTemplate.query(
                sql,
                (resultSet, rowNumber) -> mapWebhookEvent(resultSet), 
                webhookEventId.toString()
            ).stream().findFirst();
    }

    private WebhookEvent mapWebhookEvent(ResultSet resultSet) throws SQLException {
        
        UUID id = UUID.fromString(resultSet.getString("id"));
        String provider = resultSet.getString("provider");
        String eventId = resultSet.getString("event_id");
        String eventType = resultSet.getString("event_type");
        byte[] payload = resultSet.getBytes("payload");
        long timestamp = resultSet.getLong("timestamp");
        boolean signatureVerified = resultSet.getInt("signature_verified") == 1;
        String status = resultSet.getString("status");
        long receivedAt = resultSet.getLong("received_at");
        Long processedAt = getNullableLong(resultSet, "processed_at");
        String failureReason = resultSet.getString("failure_reason");

        return new WebhookEvent(
            id,
            provider,
            eventId,
            eventType,
            payload,
            timestamp,
            signatureVerified,
            status,
            receivedAt,
            processedAt,
            failureReason
        );
        
    }

    //create a helper method for our Long data types 
    private Long getNullableLong(ResultSet resultSet, String columnName) throws SQLException{
        long value = resultSet.getLong(columnName);

        if (resultSet.wasNull()) { return null;}

        return value;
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

    public int markAsProcessing(UUID webhookEventId){
        String sql = """
           UPDATE webhook_events 
           SET status = 'PROCESSING'
           WHERE id = ? 
           AND status = 'RECEIVED'
        """;

        return jdbcTemplate.update(sql, webhookEventId.toString());
    }
}
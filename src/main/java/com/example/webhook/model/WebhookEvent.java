package com.example.webhook.model;

import java.util.UUID;

public record WebhookEvent(
    UUID id,
    String provider,
    String eventId,
    String eventType,
    byte[] payload,
    long timestamp,
    boolean signatureVerified,
    String status,
    long receivedAt,
    Long processedAt,
    String failureReason
) {
}

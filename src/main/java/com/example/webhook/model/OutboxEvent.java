package com.example.webhook.model;

import java.util.UUID;

public record OutboxEvent(
    UUID id,
    UUID webhookEventId,
    String status,
    int attempts,
    long createdAt,
    Long publishedAt,
    Long nextAttemptAt,
    Long leaseUntil,
    String lastError
) {}
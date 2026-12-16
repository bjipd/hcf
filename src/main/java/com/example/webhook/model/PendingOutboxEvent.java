package com.example.webhook.model;

public record PendingOutboxEvent(
    OutboxEvent outboxEvent,
    WebhookEvent webhookEvent
) {  
}

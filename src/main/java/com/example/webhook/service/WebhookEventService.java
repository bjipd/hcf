package com.example.webhook.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.webhook.model.WebhookEvent;
import com.example.webhook.repository.WebhookEventRepository;

@Service
public class WebhookEventService {
    private final WebhookEventRepository webhookEventRepository;
    private final OutboxEventService outboxEventService;

    public WebhookEventService(WebhookEventRepository webhookEventRepository, OutboxEventService outboxEventService){
        this.webhookEventRepository = webhookEventRepository;
        this.outboxEventService = outboxEventService;
    }

    @Transactional
    public boolean recordEventAndCreateOutbox(WebhookEvent event){

        boolean eventSaved = webhookEventRepository.save(event);

        if (!eventSaved) {
            return false;
        }
        
        boolean outboxSaved = outboxEventService.createOutboxEvent(event.id());

        if (!outboxSaved) {
            throw new IllegalStateException(
                "Failed to create outbox event for webhook event: " + event.eventId()
            );
        }

        return true;
    }

    public boolean updateStatus(String provider, String eventId, String status, String failureReason){
        return webhookEventRepository.updateStatus(provider, eventId, status, failureReason) == 1;
    }
}

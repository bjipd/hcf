
package com.example.webhook.service;

import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.webhook.model.WebhookEvent;
import com.example.webhook.repository.WebhookEventRepository;

@Service
public class WebhookProcessingService {

    private final WebhookEventRepository webhookEventRepository;

    public WebhookProcessingService(
        WebhookEventRepository webhookEventRepository
    ) {
        this.webhookEventRepository = webhookEventRepository;
    }

    @Transactional
    public boolean processEvent(UUID webhookEventId) {

        // 1. Retrieve the webhook event from the database.
        WebhookEvent event = webhookEventRepository
            .findById(webhookEventId)
            .orElseThrow(() ->
                new IllegalArgumentException(
                    "Webhook event not found: " + webhookEventId
                )
            );

        // 2. Attempt to claim the event for processing.
        int rowsAffected = webhookEventRepository
            .markAsProcessing(webhookEventId);

        // Another delivery may have already claimed or processed it.
        if (rowsAffected == 0) {
            return false;
        }

        // 3. Perform the business operation.
        performBusinessOperation(event);

        // 4. Mark the event as successfully processed.
        int updatedRows = webhookEventRepository.updateStatus(
            event.provider(),
            event.eventId(),
            "PROCESSED",
            null
        );

        if (updatedRows != 1) {
            throw new IllegalStateException(
                "Could not mark webhook event as PROCESSED: "
                    + webhookEventId
            );
        }

        return true;
    }

    private void performBusinessOperation(WebhookEvent event) {

        // Temporary business operation for testing.
        System.out.println(
            "Processing webhook event: " + event.eventId()
        );
    }
}

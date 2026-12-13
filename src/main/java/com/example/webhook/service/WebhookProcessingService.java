package com.example.webhook.service;

import org.springframework.stereotype.Service;

import com.example.webhook.model.WebhookEvent;

@Service
public class WebhookProcessingService {

    private final WebhookEventService webhookEventService;

    public WebhookProcessingService(WebhookEventService webhookEventService) {
        this.webhookEventService = webhookEventService;
    }
    
    public void processEvent(WebhookEvent event) {
        // Step 1: Change status to PROCESSING.
        boolean statusUpdated = webhookEventService.updateStatus(event.provider(), event.eventId(), "PROCESSING", null);

        if(!statusUpdated){
            throw new IllegalStateException("Unable to update webhook event status to PROCESSING");
        }

        try{
            // Step 2: Perform the business operation.
            performBusinessOperation(event);

            // Step 3: Change status to PROCESSED.
            boolean finalStatusUpdated = webhookEventService.updateStatus(
                event.provider(), event.eventId(), "PROCESSED", null
            );

            if(!finalStatusUpdated){
                throw new IllegalStateException("Unable to update webhook event status to PROCESSED");
            }

        }catch(Exception e){
            // Step 4: Change status to FAILED.
            boolean failedStatusUpdated = webhookEventService.updateStatus(
                event.provider(), event.eventId(), "FAILED", e.getMessage()
            );

            if(!failedStatusUpdated){
                throw new IllegalStateException("Unable to update webhook event status to FAILED");
            }

            // Log the exception or handle it as needed
            throw new IllegalStateException("Error processing webhook event: " + e.getMessage(), e);
        }
    }

    private void performBusinessOperation(WebhookEvent event) {

        throw new RuntimeException("Unable to update customer payment record");

    }
}

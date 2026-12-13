package com.example.webhook.service;

import org.springframework.stereotype.Service;

import com.example.webhook.model.WebhookEvent;
import com.example.webhook.repository.WebhookEventRepository;

@Service
public class WebhookEventService {
    private final WebhookEventRepository webhookEventRepository;

    public WebhookEventService(WebhookEventRepository webhookEventRepository){
        this.webhookEventRepository = webhookEventRepository;
    }

    public boolean recordEvent(WebhookEvent event){
        return webhookEventRepository.save(event);
    }

    public boolean updateStatus(String provider, String eventId, String status, String failureReason){
        return webhookEventRepository.updateStatus(provider, eventId, status, failureReason) == 1;
    }
}

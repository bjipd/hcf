package com.example.webhook.service;

import java.time.Instant;
import java.util.UUID;

import org.springframework.stereotype.Service;

import com.example.webhook.model.OutboxEvent;
import com.example.webhook.repository.OutboxEventRepository;

@Service
public class OutboxEventService {

    private final OutboxEventRepository outboxEventRepository;

    public OutboxEventService(OutboxEventRepository outboxEventRepository) {
        this.outboxEventRepository = outboxEventRepository;
    }

    public boolean createOutboxEvent(UUID webhookEventId) {

        OutboxEvent outboxEvent = new OutboxEvent(
            UUID.randomUUID(),
            webhookEventId,
            "PENDING",
            0,
            Instant.now().getEpochSecond(),
            null,
            null,
            null,
            null
        );

        return outboxEventRepository.save(outboxEvent);
    }
}
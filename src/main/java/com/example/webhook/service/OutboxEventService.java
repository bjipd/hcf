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

     /**
      * * Manually retries an outbox event that exhausted its attempts.
      * *
      * * @ param outboxEventId ID of the outbox event to retry
      * * @ return true if the event was successfully reset for retry
      **/

     public boolean retryExhaustedEvent(UUID outboxEventId) {
        return outboxEventRepository.retryExhaustedEvent(outboxEventId);
     }
}
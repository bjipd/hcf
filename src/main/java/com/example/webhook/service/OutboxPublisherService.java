
package com.example.webhook.service;

import java.time.Instant;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;

import com.example.webhook.messaging.RabbitMQMessagePublisher;
import com.example.webhook.model.OutboxEvent;
import com.example.webhook.model.PendingOutboxEvent;
import com.example.webhook.repository.OutboxEventRepository;

@ConditionalOnProperty(
    name = "webhook.outbox.enabled",
    havingValue = "true",
    matchIfMissing = true
)

@Service
public class OutboxPublisherService {

    @Value("${webhook.outbox.batch-size:10}")
    private int batchSize;
    private static final int MAX_ATTEMPTS = 5;

    private final OutboxEventRepository outboxEventRepository;
    private final RabbitMQMessagePublisher rabbitMQMessagePublisher;

    public OutboxPublisherService(
            OutboxEventRepository outboxEventRepository,
            RabbitMQMessagePublisher rabbitMQMessagePublisher) {

        this.outboxEventRepository = outboxEventRepository;
        this.rabbitMQMessagePublisher = rabbitMQMessagePublisher;
    }

    @Scheduled(fixedDelayString = "${webhook.outbox.poll-interval-ms:1000}")
    public void publishPendingEvents() {

        // 1. Get the current time.
        long currentTime = Instant.now().getEpochSecond();

        // 2. Retrieve eligible outbox events.
        List<PendingOutboxEvent> pendingEvents =
            outboxEventRepository.findPendingEvents(
                currentTime,
                batchSize
            );

        // 3. Process each event independently.
        for (PendingOutboxEvent pendingEvent : pendingEvents) {

            OutboxEvent outboxEvent = pendingEvent.outboxEvent();

            // 4. Claim the event before publishing it.
            boolean claimed = outboxEventRepository.markAsPublishing(
                outboxEvent.id()
            );

            if (!claimed) {
                continue;
            }

            try {
                // 5. Publish the associated webhook event ID.
                boolean published = rabbitMQMessagePublisher.publishMessage(
                    pendingEvent.webhookEvent().id()
                );

                if (published) {

                    // 6. Mark the outbox event as published.
                    boolean updated = outboxEventRepository.markAsPublished(
                        outboxEvent.id()
                    );

                    if (updated) {
                        System.out.println(
                            "Outbox event published: " + outboxEvent.id()
                        );
                    } else {
                        System.err.println(
                            "Could not mark outbox event as PUBLISHED: "
                            + outboxEvent.id()
                        );
                    }

                } else {

                    // 7. Record the failed publication for retry.
                    recordFailure(
                        outboxEvent,
                        "RabbitMQ publication was not confirmed "
                        + "or the message was returned."
                    );
                }

            } catch (Exception exception) {

                // 8. Handle an unexpected error for this event.
                recordFailure(
                    outboxEvent,
                    exception.getMessage() != null
                        ? exception.getMessage()
                        : "Unexpected publication error."
                );
            }
        }
    }

    private void recordFailure(
            OutboxEvent outboxEvent,
            String errorMessage) {

        int nextAttempt = outboxEvent.attempts() + 1;

        long retryDelay = calculateRetryDelay(nextAttempt);

        long nextAttemptAt =
            Instant.now().getEpochSecond() + retryDelay;

        boolean updated = outboxEventRepository.markAsFailed(
            outboxEvent.id(),
            nextAttempt,
            nextAttemptAt,
            errorMessage
        );

        if (updated) {
            System.err.println(
                "Outbox publication failed. Attempt: "
                + nextAttempt
                + "/" + MAX_ATTEMPTS
                + ". Event: " + outboxEvent.id()
            );
        } else {
            System.err.println(
                "Could not update failed outbox event: "
                + outboxEvent.id()
            );
        }
    }

    private long calculateRetryDelay(int attempt) {

        // Retry delays: 5, 10, 20, 40, and 80 seconds.
        return Math.min(
            5L * (1L << (attempt - 1)),
            80L
        );
    }
}

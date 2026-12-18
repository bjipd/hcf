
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

    private static final int MAX_ATTEMPTS = 5;

    private static final long LEASE_DURATION_SECONDS = 60;

    @Value("${webhook.outbox.batch-size:10}")
    private int batchSize;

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

        long currentTime = Instant.now().getEpochSecond();

        List<PendingOutboxEvent> pendingEvents =
            outboxEventRepository.findPendingEvents(
                currentTime,
                batchSize
            );

        for (PendingOutboxEvent pendingEvent : pendingEvents) {

            OutboxEvent outboxEvent = pendingEvent.outboxEvent();

            long claimTime = Instant.now().getEpochSecond();

            long leaseUntil =
                claimTime + LEASE_DURATION_SECONDS;

            // The database returns the actual attempt number.
            Integer claimedAttempt = outboxEventRepository.markAsPublishing(
                outboxEvent.id(),
                claimTime,
                leaseUntil
            );

            // Null means another publisher claimed it,
            // or the event is no longer eligible.
            if (claimedAttempt == null) {
                continue;
            }

            try {

                boolean published = rabbitMQMessagePublisher.publishMessage(
                    pendingEvent.webhookEvent().id()
                );

                if (published) {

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

                    recordFailure(
                        outboxEvent.id(),
                        claimedAttempt,
                        "RabbitMQ publication was not confirmed "
                        + "or the message was returned."
                    );
                }

            } catch (Exception exception) {

                recordFailure(
                    outboxEvent.id(),
                    claimedAttempt,
                    exception.getMessage() != null
                        ? exception.getMessage()
                        : "Unexpected publication error."
                );
            }
        }
    }

    private void recordFailure(
            java.util.UUID outboxEventId,
            int claimedAttempt,
            String errorMessage) {

        long retryDelay = calculateRetryDelay(claimedAttempt);

        long nextAttemptAt =
            Instant.now().getEpochSecond() + retryDelay;

        boolean updated = outboxEventRepository.markAsFailed(
            outboxEventId,
            nextAttemptAt,
            errorMessage
        );

        if (updated) {
            System.err.println(
                "Outbox publication failed. Attempt: "
                + claimedAttempt
                + "/" + MAX_ATTEMPTS
                + ". Event: " + outboxEventId
            );
        } else {
            System.err.println(
                "Could not update failed outbox event: "
                + outboxEventId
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

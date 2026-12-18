
package com.example.webhook.messaging;

import java.io.IOException;
import java.util.UUID;

import com.example.webhook.config.RabbitMQConfig;
import com.example.webhook.service.WebhookProcessingService;
import com.rabbitmq.client.Channel;

import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;

@ConditionalOnProperty(
    name = "webhook.rabbitmq.consumer.enabled",
    havingValue = "true",
    matchIfMissing = true
)

@Component
public class RabbitMQMessageConsumer {

    private final WebhookProcessingService webhookProcessingService;

    public RabbitMQMessageConsumer(
        WebhookProcessingService webhookProcessingService
    ) {
        this.webhookProcessingService = webhookProcessingService;
    }

    @RabbitListener(
        queues = RabbitMQConfig.WEBHOOK_QUEUE,
        ackMode = "MANUAL"
    )
    public void receiveMessage(
        Message message,
        Channel channel
    ) throws IOException {

        long deliveryTag = message
            .getMessageProperties()
            .getDeliveryTag();

        try {
            // 1. Read the webhook event UUID from the message.
            String payload = new String(message.getBody());

            UUID webhookEventId = UUID.fromString(payload);

            System.out.println(
                "Received webhook event ID: " + webhookEventId
            );

            // 2. Process the event inside a database transaction.
            boolean processed = webhookProcessingService
                .processEvent(webhookEventId);

            if (processed) {
                System.out.println("Webhook event processed successfully.");
            } else {
                System.out.println(
                    "Webhook event already claimed or processed. "
                    + "Skipping duplicate."
                );
            }

            // 3. Acknowledge only after the processing service returns.
            channel.basicAck(deliveryTag, false);

            System.out.println("Message acknowledged!");

        } catch (Exception exception) {

            System.err.println(
                "Webhook event processing failed: "
                + exception.getMessage()
            );

            // Reject the message without immediately requeuing it.
            // Later, we will configure a dead-letter/retry strategy.
            channel.basicNack(deliveryTag, false, false);
        }
    }
}

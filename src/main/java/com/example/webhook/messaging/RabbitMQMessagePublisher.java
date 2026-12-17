
package com.example.webhook.messaging;

import java.util.UUID;
import java.util.concurrent.TimeUnit;

import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;

import com.example.webhook.config.RabbitMQConfig;

@Service
public class RabbitMQMessagePublisher {

    private final RabbitTemplate rabbitTemplate;

    public RabbitMQMessagePublisher(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public boolean publishMessage(UUID webhookEventId) {

        // 1. Create a unique correlation ID.
        CorrelationData correlationData =
            new CorrelationData(UUID.randomUUID().toString());

        // 2. Publish the webhook event UUID.
        rabbitTemplate.convertAndSend(
            RabbitMQConfig.WEBHOOK_EXCHANGE,
            RabbitMQConfig.WEBHOOK_ROUTING_KEY,
            webhookEventId.toString(),
            correlationData
        );

        try {
            // 3. Wait for RabbitMQ's publisher confirmation.
            CorrelationData.Confirm confirm =
                correlationData.getFuture().get(10, TimeUnit.SECONDS);

            // 4. Check whether RabbitMQ returned the message.
            boolean returned = correlationData.getReturned() != null;

            // 5. Publication succeeds only if ACK was received
            // and the message was not returned.
            if (confirm.ack() && !returned) {

                System.out.println(
                    "RabbitMQ confirmed and routed webhook event: "
                    + webhookEventId
                );

                return true;
            }

            if (returned) {
                System.err.println(
                    "RabbitMQ returned webhook event because it "
                    + "could not be routed: " + webhookEventId
                );
            } else {
                System.err.println(
                    "RabbitMQ rejected publication: " + confirm.reason()
                );
            }

            return false;

        } catch (Exception exception) {

            System.err.println(
                "Could not confirm RabbitMQ publication: "
                + exception.getMessage()
            );

            return false;
        }
    }
}


package com.example.webhook.messaging;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

@Component
public class RabbitMQPublisherCheck implements ApplicationRunner {

    private final RabbitMQMessagePublisher messagePublisher;

    public RabbitMQPublisherCheck(
            RabbitMQMessagePublisher messagePublisher) {

        this.messagePublisher = messagePublisher;
    }

    @Override
    public void run(ApplicationArguments args) {

        String payload = "My first RabbitMQ message!";

        messagePublisher.publishMessage(payload);

        System.out.println("Test message published: " + payload);
    }
}

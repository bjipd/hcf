
package com.example.webhook.config;

import org.springframework.amqp.rabbit.connection.Connection;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

@Component
public class RabbitMQConnectionCheck implements ApplicationRunner {

    private final ConnectionFactory connectionFactory;

    public RabbitMQConnectionCheck(ConnectionFactory connectionFactory) {
        this.connectionFactory = connectionFactory;
    }

    @Override
    public void run(ApplicationArguments args) {

        try {
            Connection connection = connectionFactory.createConnection();

            System.out.println(
                    "Successfully connected to RabbitMQ: "
                    + connection.isOpen()
            );

        } catch (Exception exception) {

            System.err.println(
                    "Failed to connect to RabbitMQ: "
                    + exception.getMessage()
            );

            throw new IllegalStateException(
                    "RabbitMQ connection check failed",
                    exception
            );
        }
    }
}

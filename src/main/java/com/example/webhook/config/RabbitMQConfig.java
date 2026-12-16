
package com.example.webhook.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {

    // Exchange name
    public static final String WEBHOOK_EXCHANGE = "webhook.events.exchange";

    // Queue name
    public static final String WEBHOOK_QUEUE =  "webhook.events.queue";

    // Routing key
    public static final String WEBHOOK_ROUTING_KEY = "webhook.events";

    /**
     * Creates a durable Direct Exchange.
     */
    @Bean
    public DirectExchange webhookExchange() {

        return new DirectExchange(
                WEBHOOK_EXCHANGE,
                true,
                false
        );
    }

    /**
     * Creates a durable Queue.
     */
    @Bean
    public Queue webhookQueue() {

        return QueueBuilder
                .durable(WEBHOOK_QUEUE)
                .build();
    }

    /**
     * Connects the queue to the exchange
     * using the specified routing key.
     */
    @Bean
    public Binding webhookBinding(
            Queue webhookQueue,
            DirectExchange webhookExchange) {

        return BindingBuilder.bind(webhookQueue).to(webhookExchange).with(WEBHOOK_ROUTING_KEY);
    }
}

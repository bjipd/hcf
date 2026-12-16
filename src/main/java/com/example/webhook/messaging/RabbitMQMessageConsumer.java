
package com.example.webhook.messaging;

import com.example.webhook.config.RabbitMQConfig;
import com.rabbitmq.client.Channel;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Component
public class RabbitMQMessageConsumer {

    @RabbitListener(
        queues = RabbitMQConfig.WEBHOOK_QUEUE,
        ackMode = "MANUAL"
    )
    public void receiveMessage(
            Message message,
            Channel channel
    ) throws IOException {

        String payload = new String(
                message.getBody()
        );

        System.out.println(
                "Received RabbitMQ message: " + payload
        );

        // Acknowledge successful processing.
        channel.basicAck(
                message.getMessageProperties().getDeliveryTag(),
                false
        );

        System.out.println("Message acknowledged!");
    }
}

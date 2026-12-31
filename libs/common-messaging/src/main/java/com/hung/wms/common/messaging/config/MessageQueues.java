package com.hung.wms.common.messaging.config;

import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Declarables;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;

/** Exchanges and queues of the system. A service declares the queues it listens to. */
public final class MessageQueues {
    public static final String EXCHANGE = "wms.messages";
    public static final String DEAD_LETTERS = "wms.dead-letters";

    private static final TopicExchange MESSAGES = new TopicExchange(EXCHANGE);
    private static final TopicExchange DEAD = new TopicExchange(DEAD_LETTERS);

    private MessageQueues() {
    }

    static Declarables exchanges() {
        Queue all = QueueBuilder.durable(DEAD_LETTERS).build();
        return new Declarables(MESSAGES, DEAD, all, BindingBuilder.bind(all).to(DEAD).with("#"));
    }

    /** A queue that gets every message of this type. */
    public static Declarables forType(String queueName, String type) {
        Queue queue = QueueBuilder.durable(queueName).deadLetterExchange(DEAD_LETTERS).build();
        return new Declarables(queue, BindingBuilder.bind(queue).to(MESSAGES).with(type));
    }

    /** A queue that gets the messages of this type that a listener gave up on. */
    // No dead letter exchange here, or a message that fails again would come back forever
    public static Declarables forDeadLetters(String queueName, String type) {
        Queue queue = QueueBuilder.durable(queueName).build();
        return new Declarables(queue, BindingBuilder.bind(queue).to(DEAD).with(type));
    }
}

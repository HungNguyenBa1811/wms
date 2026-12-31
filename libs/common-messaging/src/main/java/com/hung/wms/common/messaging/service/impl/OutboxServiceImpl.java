package com.hung.wms.common.messaging.service.impl;

import com.hung.wms.common.messaging.config.MessageQueues;
import com.hung.wms.common.messaging.config.MessagingProperties;
import com.hung.wms.common.messaging.entity.OutboxMessageEntity;
import com.hung.wms.common.messaging.repository.OutboxMessageRepository;
import com.hung.wms.common.messaging.service.OutboxService;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageBuilder;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.task.TaskExecutor;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.json.JsonMapper;

@Slf4j
@Service
public class OutboxServiceImpl implements OutboxService {
    private static final Limit BATCH = Limit.of(100);
    private static final long CONFIRM_SECONDS = 5;
    // Longer than one attempt, so that two instances do not send the same message at the same time
    private static final Duration FIRST_DELAY = Duration.ofSeconds(10);
    private static final Duration MAX_DELAY = Duration.ofMinutes(1);

    @Autowired
    private OutboxMessageRepository messages;

    @Autowired
    private RabbitTemplate rabbit;

    @Autowired
    private TransactionTemplate transaction;

    @Autowired
    @Qualifier("applicationTaskExecutor")
    private TaskExecutor executor;

    @Autowired
    private JsonMapper json;

    @Autowired
    private MessagingProperties properties;

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void add(String type, Object payload) {
        String id = messages.save(new OutboxMessageEntity(type, json.writeValueAsString(payload))).getId();
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                sendSoon(id);
            }
        });
    }

    @Override
    public void sendDue() {
        messages.findDueIds(LocalDateTime.now(), BATCH).forEach(this::send);
    }

    @Override
    @Transactional
    public void deleteOld() {
        messages.deleteSentBefore(LocalDateTime.now().minus(properties.keep()));
    }

    private void sendSoon(String id) {
        try {
            executor.execute(() -> send(id));
        } catch (RuntimeException ex) {
            // The transaction has committed, so this must not look like a failure: OutboxJob sends it later
            log.warn("Message {} waits for the next scan", id, ex);
        }
    }

    // The connection stays out of the transaction. A crash after publishing sends the message twice, the inbox ignores it
    private void send(String id) {
        try {
            OutboxMessageEntity message = transaction.execute(tx -> claim(id));
            if (message == null) return;
            try {
                publish(message);
            } catch (Exception ex) {
                if (ex instanceof InterruptedException) Thread.currentThread().interrupt();
                log.warn("Message {} ({}) was not sent, attempt {}: {}", id, message.getType(), message.getAttempts(), ex.toString());
                update(id, saved -> saved.setLastError(ex.toString()));
                return;
            }
            update(id, saved -> {
                saved.setSentAt(LocalDateTime.now());
                saved.setLastError(null);
            });
        } catch (RuntimeException ex) {
            log.warn("Outbox message {} stays in the outbox", id, ex);
        }
    }

    // Plans the next attempt before sending: other instances skip the message, and a crash leaves it due later
    private OutboxMessageEntity claim(String id) {
        OutboxMessageEntity message = messages.findByIdForUpdate(id).orElse(null);
        LocalDateTime now = LocalDateTime.now();
        if (message == null || message.getSentAt() != null || message.getNextAttemptAt().isAfter(now)) return null;
        Duration delay = FIRST_DELAY.multipliedBy(1L << Math.min(message.getAttempts(), 3));
        message.setAttempts(message.getAttempts() + 1);
        message.setNextAttemptAt(now.plus(delay.compareTo(MAX_DELAY) < 0 ? delay : MAX_DELAY));
        return message;
    }

    private void publish(OutboxMessageEntity saved) throws Exception {
        Message message = MessageBuilder.withBody(saved.getPayload().getBytes(StandardCharsets.UTF_8))
                .setContentType(MessageProperties.CONTENT_TYPE_JSON)
                .setMessageId(saved.getId())
                .build();
        CorrelationData sent = new CorrelationData(saved.getId());
        rabbit.send(MessageQueues.EXCHANGE, saved.getType(), message, sent);
        CorrelationData.Confirm confirm = sent.getFuture().get(CONFIRM_SECONDS, TimeUnit.SECONDS);
        if (!confirm.ack()) throw new IllegalStateException("Broker refused the message: " + confirm.reason());
        // The broker also confirms a message that no queue wants
        if (sent.getReturned() != null) throw new IllegalStateException("No queue for " + saved.getType());
    }

    private void update(String id, Consumer<OutboxMessageEntity> change) {
        transaction.executeWithoutResult(tx -> messages.findByIdForUpdate(id).ifPresent(change));
    }
}

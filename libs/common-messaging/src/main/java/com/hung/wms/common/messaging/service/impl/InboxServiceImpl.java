package com.hung.wms.common.messaging.service.impl;

import com.hung.wms.common.messaging.config.MessagingProperties;
import com.hung.wms.common.messaging.repository.ProcessedMessageRepository;
import com.hung.wms.common.messaging.service.InboxService;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validator;
import java.time.LocalDateTime;
import java.util.Set;
import java.util.function.Consumer;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.core.Message;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.Assert;
import tools.jackson.databind.json.JsonMapper;

@Slf4j
@Service
public class InboxServiceImpl implements InboxService {
    @Autowired
    private ProcessedMessageRepository processed;

    @Autowired
    private JsonMapper json;

    @Autowired
    private Validator validator;

    @Autowired
    private MessagingProperties properties;

    @Override
    @Transactional
    public <T> void process(Message message, Class<T> payloadType, Consumer<T> work) {
        String id = message.getMessageProperties().getMessageId();
        String queue = message.getMessageProperties().getConsumerQueue();
        Assert.hasText(id, "A message needs an ID");
        T payload = json.readValue(message.getBody(), payloadType);
        Set<ConstraintViolation<T>> violations = validator.validate(payload);
        if (!violations.isEmpty()) throw new ConstraintViolationException(violations);
        if (processed.claim(id, queue, LocalDateTime.now()) == 0) {
            log.info("Message {} was already processed by {}", id, queue);
            return;
        }
        work.accept(payload);
    }

    @Override
    @Transactional
    public void deleteOld() {
        processed.deleteProcessedBefore(LocalDateTime.now().minus(properties.keep()));
    }
}

package com.hung.wms.common.messaging.service;

import java.util.function.Consumer;
import org.springframework.amqp.core.Message;

public interface InboxService {
    /** Runs the work in one transaction and only the first time this queue gets the message. */
    <T> void process(Message message, Class<T> payloadType, Consumer<T> work);

    void deleteOld();
}

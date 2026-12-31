package com.hung.wms.common.messaging.service;

public interface OutboxService {
    /** Saves the message in the caller's transaction and sends it once that transaction has committed. */
    void add(String type, Object payload);

    /** Sends the messages that are still waiting. */
    void sendDue();

    void deleteOld();
}

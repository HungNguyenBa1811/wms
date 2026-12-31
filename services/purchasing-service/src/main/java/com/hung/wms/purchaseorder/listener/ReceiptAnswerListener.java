package com.hung.wms.purchaseorder.listener;

import com.hung.wms.common.messaging.config.MessageQueues;
import com.hung.wms.common.messaging.service.InboxService;
import com.hung.wms.purchaseorder.dto.internal.InboundReceipt;
import com.hung.wms.purchaseorder.dto.internal.ReceiptRejected;
import com.hung.wms.purchaseorder.service.PurchaseOrderReceiptService;
import org.springframework.amqp.core.Declarables;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.stereotype.Component;

/** What happened to the receipts that Purchasing sent to Inventory. */
@Component
public class ReceiptAnswerListener {
    private static final String POSTED = "purchasing.receipt-posted";
    private static final String REJECTED = "purchasing.receipt-rejected";
    private static final String UNDELIVERED = "purchasing.receipt-undelivered";

    @Autowired
    private InboxService inbox;

    @Autowired
    private PurchaseOrderReceiptService receipts;

    @Bean
    static Declarables receiptPostedQueue() {
        return MessageQueues.forType(POSTED, "receipt.posted");
    }

    @Bean
    static Declarables receiptRejectedQueue() {
        return MessageQueues.forType(REJECTED, "receipt.rejected");
    }

    @Bean
    static Declarables receiptUndeliveredQueue() {
        return MessageQueues.forDeadLetters(UNDELIVERED, "receipt.requested");
    }

    @RabbitListener(queues = POSTED)
    public void onPosted(Message message) {
        inbox.process(message, InboundReceipt.class, receipts::confirm);
    }

    @RabbitListener(queues = REJECTED)
    public void onRejected(Message message) {
        inbox.process(message, ReceiptRejected.class, receipts::reject);
    }

    @RabbitListener(queues = UNDELIVERED)
    public void onUndelivered(Message message) {
        inbox.process(message, InboundReceipt.class, receipts::markUndelivered);
    }
}

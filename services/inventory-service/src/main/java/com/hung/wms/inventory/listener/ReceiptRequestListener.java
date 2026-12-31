package com.hung.wms.inventory.listener;

import com.hung.wms.common.exception.AppException;
import com.hung.wms.common.messaging.config.MessageQueues;
import com.hung.wms.common.messaging.service.InboxService;
import com.hung.wms.common.messaging.service.OutboxService;
import com.hung.wms.common.security.AuthenticatedUser;
import com.hung.wms.inventory.dto.internal.InboundReceipt;
import com.hung.wms.inventory.dto.internal.ReceiptRejected;
import com.hung.wms.inventory.service.InboundReceiptService;
import java.util.Arrays;
import java.util.List;
import org.springframework.amqp.core.Declarables;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

/** Purchasing asks to receive an order, Inventory answers with receipt.posted or receipt.rejected. */
@Component
public class ReceiptRequestListener {
    private static final String QUEUE = "inventory.receipt-requested";

    @Autowired
    private InboxService inbox;

    @Autowired
    private OutboxService outbox;

    @Autowired
    private InboundReceiptService receipts;

    @Bean
    static Declarables receiptRequestedQueue() {
        return MessageQueues.forType(QUEUE, "receipt.requested");
    }

    // The stock, the inbox row and the answer are saved in the same transaction
    @RabbitListener(queues = QUEUE)
    public void onReceiptRequested(Message message) {
        try {
            inbox.process(message, InboundReceipt.class, receipt -> {
                actAs(new AuthenticatedUser(receipt.userId(), receipt.username(), null));
                outbox.add("receipt.posted", receipts.receive(receipt));
            });
        } catch (AppException ex) {
            // The stock was rolled back, so the refusal needs a transaction of its own
            inbox.process(message, InboundReceipt.class, receipt -> outbox.add("receipt.rejected",
                    new ReceiptRejected(receipt, ex.getMessageKey(), Arrays.asList(ex.getArgs()))));
        } finally {
            SecurityContextHolder.clearContext();
        }
    }

    // JPA auditing takes created_by from the security context
    private void actAs(AuthenticatedUser receiver) {
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(receiver, null, List.of()));
        SecurityContextHolder.setContext(context);
    }
}

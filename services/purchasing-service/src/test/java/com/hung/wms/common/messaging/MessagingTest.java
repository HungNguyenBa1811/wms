package com.hung.wms.common.messaging;

import com.hung.wms.common.messaging.config.MessageQueues;
import com.hung.wms.common.messaging.entity.OutboxMessageEntity;
import com.hung.wms.common.messaging.repository.OutboxMessageRepository;
import com.hung.wms.common.messaging.repository.ProcessedMessageRepository;
import com.hung.wms.common.messaging.service.InboxService;
import com.hung.wms.common.messaging.service.OutboxService;
import com.hung.wms.purchaseorder.dto.internal.InboundReceipt;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.quartz.CronTrigger;
import org.quartz.Scheduler;
import org.quartz.TriggerKey;
import org.springframework.amqp.AmqpConnectException;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageBuilder;
import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.core.ReturnedMessage;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.task.TaskExecutor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.IllegalTransactionStateException;
import org.springframework.transaction.support.TransactionTemplate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

@SpringBootTest
@ActiveProfiles("test")
@DisplayName("Outbox và inbox")
class MessagingTest {
    @Autowired
    private OutboxService outbox;
    @Autowired
    private InboxService inbox;
    @Autowired
    private OutboxMessageRepository messages;
    @Autowired
    private ProcessedMessageRepository processed;
    @Autowired
    private TransactionTemplate transaction;
    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private Scheduler scheduler;
    @MockitoBean
    private RabbitTemplate rabbit;
    // Another thread like the real one, but a test waits for it to see the result of the first attempt
    @MockitoBean(name = "applicationTaskExecutor")
    @Qualifier("applicationTaskExecutor")
    private TaskExecutor executor;

    @BeforeEach
    void setUp() {
        messages.deleteAll();
        processed.deleteAll();
        doAnswer(call -> {
            Thread sender = new Thread(call.<Runnable>getArgument(0));
            sender.start();
            sender.join();
            return null;
        }).when(executor).execute(any());
        brokerAnswers(true, false);
    }

    @Test
    @DisplayName("transaction commit thì gửi ngay, message bền và mang ID của dòng outbox")
    void sendsAfterCommit() {
        transaction.executeWithoutResult(tx -> {
            outbox.add("test.created", Map.of("name", "Đơn 1"));
            verifyNoInteractions(rabbit);
        });

        OutboxMessageEntity saved = messages.findAll().get(0);
        assertThat(saved.getSentAt()).isNotNull();
        assertThat(saved.getAttempts()).isOne();
        ArgumentCaptor<Message> sent = ArgumentCaptor.forClass(Message.class);
        verify(rabbit).send(eq(MessageQueues.EXCHANGE), eq("test.created"), sent.capture(), any(CorrelationData.class));
        assertThat(sent.getValue().getMessageProperties().getMessageId()).isEqualTo(saved.getId());
        assertThat(sent.getValue().getMessageProperties().getDeliveryMode()).isEqualTo(MessageDeliveryMode.PERSISTENT);
        assertThat(new String(sent.getValue().getBody(), StandardCharsets.UTF_8)).isEqualTo("{\"name\":\"Đơn 1\"}");
    }

    @Test
    @DisplayName("transaction rollback thì không có message nào")
    void rollbackSendsNothing() {
        transaction.executeWithoutResult(tx -> {
            outbox.add("test.created", "x");
            tx.setRollbackOnly();
        });

        assertThat(messages.findAll()).isEmpty();
        verifyNoInteractions(rabbit);
    }

    @Test
    void addNeedsATransaction() {
        assertThatThrownBy(() -> outbox.add("test.created", "x")).isInstanceOf(IllegalTransactionStateException.class);
    }

    @Test
    @DisplayName("broker không kết nối được: thao tác vẫn thành công, message chờ rồi được gửi ở lượt quét sau")
    void keepsTheMessageWhileTheBrokerIsDown() {
        doThrow(new AmqpConnectException(new RuntimeException("down"))).when(rabbit)
                .send(any(), any(), any(Message.class), any(CorrelationData.class));
        add();
        OutboxMessageEntity waiting = messages.findAll().get(0);
        assertThat(waiting.getSentAt()).isNull();
        assertThat(waiting.getLastError()).contains("down");
        assertThat(waiting.getNextAttemptAt()).isAfter(LocalDateTime.now().plusSeconds(5));

        outbox.sendDue();
        verifySent(1);

        brokerAnswers(true, false);
        makeDue();
        outbox.sendDue();
        outbox.sendDue();
        verifySent(2);
        OutboxMessageEntity sent = messages.findAll().get(0);
        assertThat(sent.getSentAt()).isNotNull();
        assertThat(sent.getLastError()).isNull();
    }

    @Test
    @DisplayName("broker từ chối, hoặc chưa có queue nào nhận: message chưa được coi là đã gửi")
    void refusedOrUnroutableIsNotSent() {
        brokerAnswers(false, false);
        add();
        assertThat(messages.findAll().get(0).getSentAt()).isNull();

        brokerAnswers(true, true);
        makeDue();
        outbox.sendDue();
        assertThat(messages.findAll().get(0).getSentAt()).isNull();
        assertThat(messages.findAll().get(0).getLastError()).contains("No queue for test.created");
    }

    @Test
    @DisplayName("giãn cách 10, 20, 40, 60 giây và không bao giờ bỏ cuộc")
    void backsOffUpToAMinute() {
        brokerAnswers(false, false);
        add();
        for (int seconds : new int[]{20, 40, 60, 60, 60}) {
            makeDue();
            LocalDateTime before = LocalDateTime.now();
            outbox.sendDue();
            assertThat(messages.findAll().get(0).getNextAttemptAt())
                    .isBetween(before.plusSeconds(seconds).minusNanos(1000), LocalDateTime.now().plusSeconds(seconds));
        }
    }

    @Test
    @DisplayName("một message lỗi không chặn message khác")
    void continuesAfterAFailure() {
        brokerAnswers(false, false);
        add();
        add();
        doAnswer(call -> {
            throw new AmqpConnectException(new RuntimeException("first"));
        }).doAnswer(call -> {
            call.<CorrelationData>getArgument(3).getFuture().complete(new CorrelationData.Confirm(true, null));
            return null;
        }).when(rabbit).send(any(), any(), any(Message.class), any(CorrelationData.class));

        makeDue();
        outbox.sendDue();

        assertThat(messages.findAll()).filteredOn(message -> message.getSentAt() != null).hasSize(1);
    }

    @Test
    @DisplayName("inbox: cùng message ID trên cùng queue chỉ chạy một lần, queue khác vẫn chạy")
    void processesOncePerQueue() {
        List<InboundReceipt> seen = new ArrayList<>();
        inbox.process(message("m-1", "queue-a"), InboundReceipt.class, seen::add);
        inbox.process(message("m-1", "queue-a"), InboundReceipt.class, seen::add);
        assertThat(seen).hasSize(1);
        assertThat(seen.get(0).orderId()).isEqualTo("po-1");

        inbox.process(message("m-1", "queue-b"), InboundReceipt.class, seen::add);
        inbox.process(message("m-2", "queue-a"), InboundReceipt.class, seen::add);
        assertThat(seen).hasSize(3);
    }

    @Test
    @DisplayName("inbox: xử lý lỗi thì rollback cả dấu đã xử lý, lần giao sau chạy lại")
    void failedWorkRunsAgain() {
        assertThatThrownBy(() -> inbox.process(message("m-1", "queue-a"), InboundReceipt.class, receipt -> {
            outbox.add("test.created", receipt);
            throw new IllegalStateException("boom");
        })).hasMessage("boom");
        assertThat(processed.findAll()).isEmpty();
        assertThat(messages.findAll()).isEmpty();

        List<InboundReceipt> seen = new ArrayList<>();
        inbox.process(message("m-1", "queue-a"), InboundReceipt.class, seen::add);
        assertThat(seen).hasSize(1);
    }

    @Test
    @DisplayName("chỉ dọn message đã gửi và đã xử lý quá 30 ngày")
    void cleanup() {
        add();
        add();
        add();
        List<OutboxMessageEntity> all = messages.findAll();
        LocalDateTime old = LocalDateTime.now().minusDays(31);
        jdbc.update("UPDATE outbox_messages SET created_at = ?", old);
        jdbc.update("UPDATE outbox_messages SET sent_at = ? WHERE id = ?", old, all.get(0).getId());
        jdbc.update("UPDATE outbox_messages SET sent_at = NULL WHERE id = ?", all.get(1).getId());
        inbox.process(message("old", "queue-a"), InboundReceipt.class, receipt -> { });
        jdbc.update("UPDATE processed_messages SET processed_at = ?", old);
        inbox.process(message("new", "queue-a"), InboundReceipt.class, receipt -> { });

        outbox.deleteOld();
        inbox.deleteOld();

        assertThat(messages.findAll()).extracting(OutboxMessageEntity::getId)
                .containsExactlyInAnyOrder(all.get(1).getId(), all.get(2).getId());
        assertThat(processed.findAll()).extracting("messageId").containsExactly("new");
    }

    @Test
    void jobsAreScheduled() throws Exception {
        CronTrigger scan = (CronTrigger) scheduler.getTrigger(TriggerKey.triggerKey("outbox"));
        assertThat(scan.getCronExpression()).isEqualTo("0/10 * * * * ?");
        assertThat(scan.getMisfireInstruction()).isEqualTo(CronTrigger.MISFIRE_INSTRUCTION_DO_NOTHING);
        assertThat(scheduler.getTrigger(TriggerKey.triggerKey("message-cleanup"))).isNotNull();
    }

    private void add() {
        transaction.executeWithoutResult(tx -> outbox.add("test.created", "x"));
    }

    private void makeDue() {
        jdbc.update("UPDATE outbox_messages SET next_attempt_at = ?", LocalDateTime.now().minusSeconds(1));
    }

    private void verifySent(int times) {
        verify(rabbit, times(times)).send(any(), any(), any(Message.class), any(CorrelationData.class));
    }

    private void brokerAnswers(boolean ack, boolean returned) {
        doAnswer(call -> {
            CorrelationData correlation = call.getArgument(3);
            if (returned)
                correlation.setReturned(new ReturnedMessage(call.getArgument(2), 312, "NO_ROUTE", "x", "y"));
            correlation.getFuture().complete(new CorrelationData.Confirm(ack, null));
            return null;
        }).when(rabbit).send(any(), any(), any(Message.class), any(CorrelationData.class));
    }

    private static Message message(String id, String queue) {
        Message message = MessageBuilder.withBody("""
                {"orderId": "po-1", "warehouseId": "w-1", "userId": "u-1", "username": "staff", "items": [], "addedLater": 1}
                """.getBytes(StandardCharsets.UTF_8)).setMessageId(id).build();
        message.getMessageProperties().setConsumerQueue(queue);
        return message;
    }
}

package com.hung.wms.concurrency;

import com.hung.wms.common.messaging.entity.OutboxMessageEntity;
import com.hung.wms.common.messaging.service.InboxService;
import com.hung.wms.common.messaging.service.OutboxService;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.stream.IntStream;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageBuilder;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.beans.factory.annotation.Autowired;
import static org.mockito.ArgumentMatchers.eq;
import com.hung.wms.common.exception.BadRequestException;
import com.hung.wms.common.exception.InvalidStateException;
import com.hung.wms.common.security.AuthenticatedUser;
import com.hung.wms.supplier.entity.SupplierEntity;
import java.util.List;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;

@DisplayName("Purchase order: receive / add item song song")
class PurchaseOrderConcurrencyTest extends ConcurrencyTestSupport {
    @Autowired
    private OutboxService outbox;
    @Autowired
    private InboxService inbox;

    private String warehouse;
    private String product;
    private SupplierEntity supplier;

    @BeforeEach
    void setUp() {
        warehouse = newWarehouse();
        product = newProduct();
        supplier = newSupplier();
    }

    // ---------- Receive cùng 1 PO (lock PO) ----------

    @Test
    @DisplayName("Receive cùng 1 PO: request thứ hai phải chờ lock rồi thấy phiếu đã có, chỉ 1 message được ghi")
    void receiveSamePurchaseOrder_secondWaitsForLock_thenSendsNothing() {
        String po = newPurchaseOrder(supplier.getId(), warehouse, List.of(itemRequest(product, 5)));

        HeldTransaction first = holdTransaction(() -> receive(po));
        Future<Void> second = async(() -> receive(po));

        assertBlocked(second);
        assertThat(first.commit()).isNull();
        assertThat(outcome(second)).isNull();

        assertThat(status(po)).isEqualTo("RECEIVING");
        assertThat(requestedReceipts(po)).hasSize(1);
    }

    @Test
    @DisplayName("Receive cùng 1 PO từ 10 thread với 10 lô khác nhau: 1 thành công, 9 cái còn lại 409, chỉ 1 message")
    void receiveSamePurchaseOrder_manyThreads_onlyOneSucceeds() {
        String po = newPurchaseOrder(supplier.getId(), warehouse, List.of(itemRequest(product, 5)));

        List<Throwable> results = outcomes(runTogether(IntStream.range(0, 10)
                .<Runnable>mapToObj(i -> () -> receive(po, "LOT-" + i, null)).toList()));

        assertThat(successCount(results)).isEqualTo(1);
        assertThat(results).filteredOn(r -> r != null).allMatch(r -> r instanceof InvalidStateException);
        assertThat(requestedReceipts(po)).hasSize(1);
    }

    @Test
    @DisplayName("Đơn đang RECEIVING không nhận thêm item")
    void receivingOrderIsFrozen() {
        String po = newPurchaseOrder(supplier.getId(), warehouse, List.of(itemRequest(product, 5)));
        receive(po);
        assertThatThrownBy(() -> addItem(po, newProduct(), 1)).isInstanceOf(InvalidStateException.class);
    }

    @Test
    @DisplayName("Quá hạn, 6 lần bấm gửi lại cùng lúc: chỉ thêm đúng 1 message")
    void manyRetriesSendOneMessage() {
        String po = newPurchaseOrder(supplier.getId(), warehouse, List.of(itemRequest(product, 5)));
        receive(po);
        transactionTemplate.executeWithoutResult(tx ->
                purchaseOrderRepository.findByIdForUpdate(po).orElseThrow().setReceiptDueAt(null));
        AuthenticatedUser receiver = new AuthenticatedUser(SEED_USER_ID, SEED_USERNAME, "ADMIN");

        List<Throwable> results = outcomes(runTogether(6, () -> receiptService.retry(po, receiver)));

        assertThat(successCount(results)).isEqualTo(1);
        assertThat(requestedReceipts(po)).hasSize(2);
    }

    // ---------- Outbox và inbox ----------

    @Test
    @DisplayName("Hai instance quét outbox cùng lúc: mỗi message chỉ được gửi 1 lần")
    void twoInstancesSendEachMessageOnce() {
        transactionTemplate.executeWithoutResult(tx -> messages.deleteAllInBatch());
        AtomicInteger sent = new AtomicInteger();
        transactionTemplate.executeWithoutResult(tx -> IntStream.range(0, 20)
                .forEach(i -> messages.save(new OutboxMessageEntity("test.created", "{}"))));
        doAnswer(call -> {
            sent.incrementAndGet();
            Thread.sleep(20);
            call.<CorrelationData>getArgument(3).getFuture().complete(new CorrelationData.Confirm(true, null));
            return null;
        }).when(rabbit).send(any(), eq("test.created"), any(Message.class), any(CorrelationData.class));

        assertThat(outcomes(runTogether(3, outbox::sendDue))).containsOnlyNulls();

        assertThat(sent.get()).isEqualTo(20);
        assertThat(messages.findAll()).filteredOn(message -> message.getType().equals("test.created"))
                .allMatch(message -> message.getSentAt() != null);
    }

    @Test
    @DisplayName("Cùng một message tới 2 consumer cùng lúc: cái thứ hai chờ, rồi bỏ qua; cái đầu rollback thì cái thứ hai chạy")
    void duplicateMessageWaitsForTheFirst() {
        AtomicInteger runs = new AtomicInteger();
        Message message = message();
        HeldTransaction first = holdTransaction(() -> inbox.process(message, Object.class, body -> runs.incrementAndGet()));
        Future<Void> second = async(() -> inbox.process(message, Object.class, body -> runs.incrementAndGet()));
        assertBlocked(second);
        assertThat(first.commit()).isNull();
        assertThat(outcome(second)).isNull();
        assertThat(runs.get()).isEqualTo(1);

        Message rolledBack = message();
        CountDownLatch started = new CountDownLatch(1);
        Future<Void> failing = async(() -> inbox.process(rolledBack, Object.class, body -> {
            started.countDown();
            sleep();
            throw new IllegalStateException("rolled back");
        }));
        Future<Void> next = async(() -> {
            started.await();
            inbox.process(rolledBack, Object.class, body -> runs.incrementAndGet());
            return null;
        });
        assertThat(outcome(failing)).hasMessage("rolled back");
        assertThat(outcome(next)).isNull();
        assertThat(runs.get()).isEqualTo(2);
    }

    private static void sleep() {
        try {
            Thread.sleep(700);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private static Message message() {
        Message message = MessageBuilder.withBody("{}".getBytes()).setMessageId(UUID.randomUUID().toString()).build();
        message.getMessageProperties().setConsumerQueue("test");
        return message;
    }

    // ---------- Add item (lock PO + check trùng product) ----------

    @Test
    @DisplayName("Add cùng 1 product vào cùng 1 PO: request thứ hai chờ lock rồi bị 400 trùng product")
    void addSameProductToSamePurchaseOrder_secondWaitsForLock_thenDuplicate() {
        String po = newEmptyPurchaseOrder(supplier.getId(), warehouse);

        HeldTransaction first = holdTransaction(() -> addItem(po, product, 3));
        Future<Void> second = async(() -> addItem(po, product, 4));

        assertBlocked(second);
        assertThat(first.commit()).isNull();
        assertThat(outcome(second)).isInstanceOf(BadRequestException.class);
        assertThat(itemCount(po)).isEqualTo(1);
    }

    @Test
    @DisplayName("Add cùng 1 product vào cùng 1 PO từ 8 thread: PO chỉ có 1 item")
    void addSameProductToSamePurchaseOrder_manyThreads_onlyOneItem() {
        String po = newEmptyPurchaseOrder(supplier.getId(), warehouse);

        List<Throwable> results = outcomes(runTogether(8, () -> addItem(po, product, 3)));

        assertThat(successCount(results)).isEqualTo(1);
        assertThat(results).filteredOn(r -> r != null).allMatch(r -> r instanceof BadRequestException);
        assertThat(itemCount(po)).isEqualTo(1);
    }

    // ---------- Add item vs receive trên cùng PO ----------

    @Test
    @DisplayName("Receive đang chạy thì add item: add item chờ lock rồi bị 409, không có item lọt vào PO đã RECEIVED")
    void receiveThenAddItem_addItemWaits_thenInvalidState() {
        String po = newPurchaseOrder(supplier.getId(), warehouse, List.of(itemRequest(product, 5)));
        String another = newProduct();

        HeldTransaction receiving = holdTransaction(() -> receive(po));
        Future<Void> adding = async(() -> addItem(po, another, 7));

        assertBlocked(adding);
        assertThat(receiving.commit()).isNull();
        assertThat(outcome(adding)).isInstanceOf(InvalidStateException.class);

        assertThat(itemCount(po)).isEqualTo(1);
    }

    @Test
    @DisplayName("Add item đang chạy thì receive: receive chờ lock rồi nhập kho cả item vừa thêm")
    void addItemThenReceive_receiveWaits_thenIncludesNewItem() {
        String po = newPurchaseOrder(supplier.getId(), warehouse, List.of(itemRequest(product, 5)));
        String another = newProduct();

        HeldTransaction adding = holdTransaction(() -> addItem(po, another, 7));
        Future<Void> receiving = async(() -> receive(po));

        assertBlocked(receiving);
        assertThat(adding.commit()).isNull();
        assertThat(outcome(receiving)).isNull();

        assertThat(requestedReceipts(po)).singleElement().satisfies(receipt -> assertThat(receipt.items()).hasSize(2)
                .anyMatch(item -> item.productId().equals(another) && item.quantity() == 7));
    }
}

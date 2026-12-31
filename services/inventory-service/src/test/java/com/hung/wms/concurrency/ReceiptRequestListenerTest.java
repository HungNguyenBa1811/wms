package com.hung.wms.concurrency;

import com.hung.wms.common.messaging.entity.OutboxMessageEntity;
import com.hung.wms.common.messaging.repository.OutboxMessageRepository;
import com.hung.wms.inventory.dto.internal.InboundReceipt;
import com.hung.wms.inventory.dto.internal.LotReceipt;
import com.hung.wms.inventory.dto.internal.ReceiptRejected;
import com.hung.wms.inventory.listener.ReceiptRequestListener;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageBuilder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.context.SecurityContextHolder;
import tools.jackson.databind.json.JsonMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("Inventory xử lý receipt.requested")
class ReceiptRequestListenerTest extends ConcurrencyTestSupport {
    @Autowired
    private ReceiptRequestListener listener;
    @Autowired
    private OutboxMessageRepository messages;
    @Autowired
    private JsonMapper json;

    private String warehouse;
    private String product;

    @BeforeEach
    void setUp() {
        warehouse = newWarehouse().getId();
        product = newProduct();
    }

    @Test
    @DisplayName("cộng kho, ghi người nhận và trả lời receipt.posted; giao lại message thì không làm gì thêm")
    void postsOnceAndAnswers() {
        InboundReceipt receipt = receipt("po-" + product, warehouse, "LOT-1", null);
        Message message = message(receipt);

        listener.onReceiptRequested(message);
        listener.onReceiptRequested(message);

        assertStock(7, 1);
        assertThat(stockMovementRepository.findAll()).filteredOn(movement -> movement.getProductId().equals(product))
                .singleElement().satisfies(movement -> assertThat(movement.getCreatedBy()).isEqualTo("staff"));
        assertThat(answers(receipt.orderId())).singleElement().satisfies(answer -> {
            assertThat(answer.getType()).isEqualTo("receipt.posted");
            assertThat(json.readValue(answer.getPayload(), InboundReceipt.class)).isEqualTo(receipt);
        });
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
    }

    @Test
    @DisplayName("message khác cho cùng đơn, kể cả khác lô: không cộng thêm, trả lời bằng phiếu đã ghi")
    void anotherMessageForTheSameOrder() {
        InboundReceipt first = receipt("po-" + product, warehouse, "LOT-1", null);
        listener.onReceiptRequested(message(first));
        listener.onReceiptRequested(message(first));
        listener.onReceiptRequested(message(receipt(first.orderId(), warehouse, "LOT-2", null)));

        assertStock(7, 1);
        assertThat(answers(first.orderId())).hasSize(3).allSatisfy(answer -> {
            assertThat(answer.getType()).isEqualTo("receipt.posted");
            assertThat(json.readValue(answer.getPayload(), InboundReceipt.class)).isEqualTo(first);
        });
    }

    @Test
    @DisplayName("lô đã có với hạn khác, hoặc kho đã xóa: rollback kho, trả lời receipt.rejected đúng 1 lần")
    void refusesWithAReason() {
        listener.onReceiptRequested(message(receipt("po-" + product, warehouse, "LOT-1", LocalDate.of(2999, 1, 1))));
        InboundReceipt mismatch = receipt("po2-" + product, warehouse, "LOT-1", LocalDate.of(2999, 2, 2));
        Message message = message(mismatch);
        listener.onReceiptRequested(message);
        listener.onReceiptRequested(message);

        assertStock(7, 1);
        assertThat(inbound.findByOrderId(mismatch.orderId())).isEmpty();
        assertThat(answers(mismatch.orderId())).singleElement().satisfies(answer -> {
            assertThat(answer.getType()).isEqualTo("receipt.rejected");
            ReceiptRejected rejected = json.readValue(answer.getPayload(), ReceiptRejected.class);
            assertThat(rejected.receipt()).isEqualTo(mismatch);
            assertThat(rejected.reason()).isEqualTo("lot.expiryMismatch");
            assertThat(rejected.args()).containsExactly("LOT-1", product, "2999-01-01");
        });

        InboundReceipt noWarehouse = receipt("po3-" + product, "missing", "LOT-9", null);
        listener.onReceiptRequested(message(noWarehouse));
        assertThat(answers(noWarehouse.orderId())).singleElement().satisfies(answer ->
                assertThat(json.readValue(answer.getPayload(), ReceiptRejected.class).reason()).isEqualTo("warehouse.notFound"));

        // The corrected receipt is a new message for the same order
        listener.onReceiptRequested(message(receipt(mismatch.orderId(), warehouse, "LOT-1", LocalDate.of(2999, 1, 1))));
        assertStock(14, 2);
    }

    @Test
    @DisplayName("message hỏng bị từ chối, không để lại dấu vết")
    void invalidPayloadFails() {
        Message message = message(receipt("po-" + product, warehouse, " ", null));
        assertThatThrownBy(() -> listener.onReceiptRequested(message)).hasMessageContaining("lotNumber");
        assertStock(0, 0);
        assertThat(answers("po-" + product)).isEmpty();
    }

    @Test
    @DisplayName("8 bản của cùng một message và 8 message khác của cùng đơn tới cùng lúc: kho cộng đúng 1 lần")
    void concurrentDuplicates() {
        InboundReceipt receipt = receipt("po-" + product, warehouse, "LOT-1", null);
        Message same = message(receipt);
        List<Runnable> deliveries = new java.util.ArrayList<>();
        for (int i = 0; i < 8; i++) {
            deliveries.add(() -> deliver(same));
            deliveries.add(() -> deliver(message(receipt)));
        }

        assertThat(outcomes(runTogether(deliveries))).containsOnlyNulls();

        assertStock(7, 1);
    }

    // The listener container retries like this, here only for a deadlock between the waiters
    private void deliver(Message message) {
        for (int attempt = 1; ; attempt++) {
            try {
                listener.onReceiptRequested(message);
                return;
            } catch (org.springframework.dao.PessimisticLockingFailureException deadlock) {
                if (attempt == 5) throw deadlock;
            }
        }
    }

    private void assertStock(int quantity, int movements) {
        assertThat(inventoryQuantity(warehouse, product)).isEqualTo(quantity);
        assertThat(stockMovementCount(warehouse, product)).isEqualTo(movements);
    }

    private List<OutboxMessageEntity> answers(String orderId) {
        return messages.findAll().stream().filter(message -> message.getPayload().contains('"' + orderId + '"'))
                .sorted(Comparator.comparing(OutboxMessageEntity::getCreatedAt)).toList();
    }

    private InboundReceipt receipt(String orderId, String warehouseId, String lot, LocalDate expiry) {
        return new InboundReceipt(orderId, warehouseId, "user-1", "staff", List.of(new LotReceipt(product, lot, expiry, 7)));
    }

    private Message message(InboundReceipt receipt) {
        Message message = MessageBuilder.withBody(json.writeValueAsBytes(receipt))
                .setMessageId(UUID.randomUUID().toString()).build();
        message.getMessageProperties().setConsumerQueue("inventory.receipt-requested");
        return message;
    }
}

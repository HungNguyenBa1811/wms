package com.hung.wms.purchaseorder.service;

import com.hung.wms.common.exception.AppException;
import com.hung.wms.common.exception.BadRequestException;
import com.hung.wms.common.exception.InvalidStateException;
import com.hung.wms.common.exception.ResourceNotFoundException;
import com.hung.wms.common.messaging.entity.OutboxMessageEntity;
import com.hung.wms.common.messaging.repository.OutboxMessageRepository;
import com.hung.wms.common.security.AuthenticatedUser;
import com.hung.wms.purchaseorder.client.CatalogClient;
import com.hung.wms.purchaseorder.client.InventoryClient;
import com.hung.wms.purchaseorder.dto.internal.InboundReceipt;
import com.hung.wms.purchaseorder.dto.internal.InboundReceipt.LotReceipt;
import com.hung.wms.purchaseorder.dto.internal.ReceiptRejected;
import com.hung.wms.purchaseorder.dto.internal.ReceivePurchaseOrderCommand;
import com.hung.wms.purchaseorder.dto.request.PurchaseOrderItemRequest;
import com.hung.wms.purchaseorder.dto.request.PurchaseOrderRequest;
import com.hung.wms.purchaseorder.dto.request.ReceiveItemRequest;
import com.hung.wms.purchaseorder.dto.response.PurchaseOrderResponse;
import com.hung.wms.purchaseorder.repository.PurchaseOrderRepository;
import com.hung.wms.supplier.entity.SupplierEntity;
import com.hung.wms.supplier.repository.SupplierRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import org.assertj.core.api.InstanceOfAssertFactories;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import tools.jackson.databind.json.JsonMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.AdditionalAnswers.returnsFirstArg;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anySet;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@SpringBootTest
@ActiveProfiles("test")
@DisplayName("Nhận hàng qua message")
class PurchaseOrderReceiptServiceTest {
    private static final AuthenticatedUser RECEIVER = new AuthenticatedUser("user-1", "staff", "WAREHOUSE_STAFF");
    private static final String A = "product-a";
    private static final String B = "product-b";

    @Autowired
    private PurchaseOrderService orders;
    @Autowired
    private PurchaseOrderReceiptService receipts;
    @Autowired
    private PurchaseOrderRepository orderRepository;
    @Autowired
    private SupplierRepository supplierRepository;
    @Autowired
    private OutboxMessageRepository messages;
    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private JsonMapper json;
    @MockitoBean
    private CatalogClient catalog;
    @MockitoBean
    private InventoryClient inventory;

    @BeforeEach
    void stubClients() {
        LocaleContextHolder.setLocale(Locale.ENGLISH);
        when(inventory.activeWarehouse(anyString())).thenReturn(true);
        when(catalog.activeIds(anySet())).thenAnswer(returnsFirstArg());
    }

    @AfterEach
    void clean() {
        LocaleContextHolder.resetLocaleContext();
        messages.deleteAll();
        orderRepository.deleteAll();
        supplierRepository.deleteAll();
    }

    // ---------- Người dùng bấm nhận ----------

    @Test
    @DisplayName("nhận: lưu phiếu, đơn RECEIVING và đúng một message, không gọi Inventory")
    void savesTheReceiptAndAsksInventory() {
        String id = newOrder(A, B);
        LocalDate expiry = LocalDate.now().plusMonths(6);

        // Lines in another order than the items, lot numbers not normalized
        PurchaseOrderResponse order = receive(id, line(B, "LOT-B", null), line(A, "  lot-a ", expiry));

        assertThat(order.getStatus()).isEqualTo("RECEIVING");
        assertThat(order.isReceiptOverdue()).isFalse();
        assertThat(sent(id)).containsExactly(new InboundReceipt(id, "warehouse-1", "user-1", "staff",
                List.of(new LotReceipt(A, "LOT-A", expiry, 5), new LotReceipt(B, "LOT-B", null, 5))));
        verify(inventory, never()).findReceipt(any());
    }

    @Test
    @DisplayName("bấm nhận lại cùng nội dung: trả lại đơn, không gửi thêm; khác lô hoặc khác người: 409")
    void repeatedRequestSendsNothing() {
        String id = receivingOrder();

        assertThat(receive(id, line(A, "LOT-1", null)).getStatus()).isEqualTo("RECEIVING");
        assertThatThrownBy(() -> receive(id, line(A, "LOT-2", null)))
                .isInstanceOf(InvalidStateException.class).hasMessage("receipt.unconfirmed");
        assertThatThrownBy(() -> receipts.receive(new ReceivePurchaseOrderCommand(id, List.of(line(A, "LOT-1", null)),
                new AuthenticatedUser("user-2", "other", "WAREHOUSE_STAFF")))).hasMessage("receipt.otherReceiver");

        assertThat(sent(id)).hasSize(1);
    }

    @Test
    @DisplayName("request sai không để lại message nào")
    void rejectsInvalidRequests() {
        String id = newOrder(A, B);
        assertThatThrownBy(() -> receive("missing", line(A, "LOT-1", null)))
                .isInstanceOf(ResourceNotFoundException.class).hasMessageContaining("missing");
        assertThatThrownBy(() -> receive(newOrder(), line(A, "LOT-1", null)))
                .isInstanceOf(BadRequestException.class).hasMessage("order.receiveWithoutItems");
        assertThatThrownBy(() -> receive(id, line(A, "LOT-1", null)))
                .isInstanceOf(BadRequestException.class).hasMessage("order.missingLot [" + B + "]");
        assertThatThrownBy(() -> receive(id, line(A, "LOT-1", null), line(B, "LOT-1", null), line("x", "LOT-1", null)))
                .isInstanceOf(BadRequestException.class).hasMessage("order.productNotInOrder [x]");

        assertThat(status(id)).isEqualTo("PENDING");
        assertThat(messages.findAll()).isEmpty();
    }

    // ---------- Inventory trả lời ----------

    @Test
    @DisplayName("receipt.posted: đơn RECEIVED, ghi người nhận gốc; message lặp lại không đổi gì; nhận tiếp trả 409")
    void postedReceivesTheOrder() {
        String id = receivingOrder();
        LocalDateTime before = LocalDateTime.now().minusSeconds(1);

        receipts.confirm(sent(id).get(0));

        PurchaseOrderResponse order = orders.findPurchaseOrderById(id);
        assertThat(order.getStatus()).isEqualTo("RECEIVED");
        assertThat(order.getReceivedBy().getId()).isEqualTo("user-1");
        assertThat(order.getReceivedBy().getUsername()).isEqualTo("staff");
        assertThat(order.getReceivedAt()).isBetween(before, LocalDateTime.now().plusSeconds(1));
        assertThat(order.getLastError()).isNull();

        receipts.confirm(sent(id).get(0));
        receipts.reject(new ReceiptRejected(sent(id).get(0), "receipt.unexpectedError", List.of()));
        receipts.markUndelivered(sent(id).get(0));
        assertThat(orders.findPurchaseOrderById(id)).usingRecursiveComparison().isEqualTo(order);
        assertThatThrownBy(() -> receive(id, line(A, "LOT-1", null))).isInstanceOf(InvalidStateException.class)
                .extracting("data").asInstanceOf(InstanceOfAssertFactories.MAP).containsEntry("purchaseOrderId", id);
        assertThatThrownBy(() -> receipts.retry(id, RECEIVER)).hasMessage("receipt.notAwaiting");
        assertThat(sent(id)).hasSize(1);
    }

    @Test
    @DisplayName("receipt.rejected: đơn về PENDING kèm lý do theo ngôn ngữ người đọc, nhận lại với lô khác được")
    void rejectedReopensTheOrder() {
        String id = receivingOrder();
        receipts.reject(new ReceiptRejected(sent(id).get(0), "lot.expiryMismatch", List.of("LOT-1", A, "2027-06-30")));

        assertThat(status(id)).isEqualTo("PENDING");
        assertThat(lastError(id)).isEqualTo("Lot LOT-1 of product product-a is already in stock with expiry date 2027-06-30");
        LocaleContextHolder.setLocale(Locale.forLanguageTag("vi"));
        assertThat(lastError(id)).contains("LOT-1").contains("hạn sử dụng 2027-06-30");

        receive(id, line(A, "LOT-2", null));
        assertThat(lastError(id)).isNull();
        // The refusal of the first receipt arrives again
        receipts.reject(new ReceiptRejected(sent(id).get(0), "lot.expiryMismatch", List.of("LOT-1", A, "2027-06-30")));
        assertThat(status(id)).isEqualTo("RECEIVING");
        receipts.confirm(sent(id).get(1));
        assertThat(status(id)).isEqualTo("RECEIVED");
    }

    @Test
    @DisplayName("lỗi lưu dạng câu từ phiên bản cũ thì giữ nguyên")
    void keepsAPlainSentence() {
        String id = receivingOrder();
        jdbc.update("UPDATE purchase_orders SET last_error = ? WHERE id = ?", "Inventory service is unavailable", id);
        assertThat(lastError(id)).isEqualTo("Inventory service is unavailable");
    }

    @Test
    @DisplayName("Inventory bỏ cuộc: đơn cần kiểm tra, người nhận gửi lại được, người khác thì không")
    void undeliveredCanBeSentAgain() {
        String id = receivingOrder();
        receipts.markUndelivered(sent(id).get(0));

        PurchaseOrderResponse order = orders.findPurchaseOrderById(id);
        assertThat(order.getStatus()).isEqualTo("RECEIVING");
        assertThat(order.isReceiptOverdue()).isTrue();
        assertThat(order.getLastError()).startsWith("Inventory could not process this receipt");

        assertThatThrownBy(() -> receipts.retry(id, new AuthenticatedUser("user-2", "other", "ADMIN")))
                .hasMessage("receipt.otherReceiver");
        assertThat(receipts.retry(id, RECEIVER).isReceiptOverdue()).isFalse();
        assertThat(sent(id)).hasSize(2);
        assertThat(sent(id).get(1)).isEqualTo(sent(id).get(0));
        // A second click right after the first one
        assertThatThrownBy(() -> receipts.retry(id, RECEIVER)).hasMessage("receipt.stillSending");
    }

    // ---------- Quá hạn trả lời và đối soát ----------

    @Test
    @DisplayName("còn trong hạn thì chưa cho gửi lại hay đối soát, quá hạn thì cho")
    void waitsForTheAnswerFirst() {
        String id = receivingOrder();
        assertThatThrownBy(() -> receipts.retry(id, RECEIVER)).hasMessage("receipt.stillSending");
        assertThatThrownBy(() -> receipts.reconcile(id)).hasMessage("receipt.stillSending");
        verify(inventory, never()).findReceipt(any());

        makeOverdue(id);
        assertThat(orders.findPurchaseOrderById(id).isReceiptOverdue()).isTrue();
        assertThat(receipts.retry(id, RECEIVER).getStatus()).isEqualTo("RECEIVING");
    }

    @Test
    @DisplayName("đối soát: Inventory đã ghi -> RECEIVED; chưa ghi -> PENDING")
    void reconcileFollowsInventory() {
        String posted = receivingOrder();
        makeOverdue(posted);
        when(inventory.findReceipt(posted)).thenReturn(Optional.of(sent(posted).get(0)));
        assertThat(receipts.reconcile(posted).getStatus()).isEqualTo("RECEIVED");

        String missing = receivingOrder();
        makeOverdue(missing);
        assertThat(receipts.reconcile(missing).getStatus()).isEqualTo("PENDING");
        assertThatThrownBy(() -> receipts.reconcile(missing)).hasMessage("receipt.notAwaiting");
    }

    @Test
    @DisplayName("đối soát khi Inventory tắt: lỗi 503, đơn giữ nguyên")
    void reconcileNeedsInventory() {
        String id = receivingOrder();
        makeOverdue(id);
        when(inventory.findReceipt(id))
                .thenThrow(new AppException(HttpStatus.SERVICE_UNAVAILABLE, "service.unavailable", "Inventory"));
        assertThatThrownBy(() -> receipts.reconcile(id)).hasMessageStartingWith("service.unavailable");
        assertThat(status(id)).isEqualTo("RECEIVING");
    }

    @Test
    @DisplayName("trong lúc hỏi Inventory thì người nhận gửi lại, hoặc câu trả lời vừa tới")
    void reconcileChecksTheOrderAgain() {
        String resent = receivingOrder();
        makeOverdue(resent);
        when(inventory.findReceipt(resent)).thenAnswer(call -> {
            receipts.retry(resent, RECEIVER);
            return Optional.empty();
        });
        assertThatThrownBy(() -> receipts.reconcile(resent)).hasMessage("receipt.stillSending");
        assertThat(status(resent)).isEqualTo("RECEIVING");

        String answered = receivingOrder();
        makeOverdue(answered);
        when(inventory.findReceipt(answered)).thenAnswer(call -> {
            receipts.confirm(sent(answered).get(0));
            return Optional.of(sent(answered).get(0));
        });
        assertThat(receipts.reconcile(answered).getStatus()).isEqualTo("RECEIVED");
    }

    @Test
    @DisplayName("hai admin đối soát, đơn đã được nhận lại với lô khác: lần đối soát cũ không mở lại phiếu mới")
    void staleReconciliationCannotReopenAReplacement() {
        String id = receivingOrder();
        makeOverdue(id);
        when(inventory.findReceipt(id)).thenAnswer(call -> {
            assertThat(receipts.reconcile(id).getStatus()).isEqualTo("PENDING");
            receive(id, line(A, "LOT-2", null));
            makeOverdue(id);
            return Optional.empty();
        }).thenReturn(Optional.empty());

        assertThatThrownBy(() -> receipts.reconcile(id)).hasMessage("receipt.changed");
        assertThat(status(id)).isEqualTo("RECEIVING");
    }

    // ---------- Phiếu cũ tới muộn ----------

    @Test
    @DisplayName("phiếu cũ được ghi sau khi đối soát mở lại đơn: đơn tự thành RECEIVED theo kho")
    void latePostingReceivesAReopenedOrder() {
        String id = receivingOrder();
        makeOverdue(id);
        receipts.reconcile(id);
        assertThat(status(id)).isEqualTo("PENDING");

        receipts.confirm(sent(id).get(0));

        assertThat(status(id)).isEqualTo("RECEIVED");
        assertThat(lastError(id)).isNull();
    }

    @Test
    @DisplayName("phiếu cũ được ghi khi đơn đang chờ phiếu với lô khác: RECEIVED kèm lời nhắc kiểm tra")
    void latePostingWinsOverTheReplacement() {
        String id = receivingOrder();
        makeOverdue(id);
        receipts.reconcile(id);
        receive(id, line(A, "LOT-2", null));

        receipts.confirm(sent(id).get(0));

        assertThat(status(id)).isEqualTo("RECEIVED");
        assertThat(lastError(id)).startsWith("Inventory had already posted an earlier receipt");
    }

    @Test
    @DisplayName("kho đã ghi nhưng đơn vừa thêm item: không nhận thiếu, báo cần kiểm tra")
    void postingWithoutAnAddedItemNeedsACheck() {
        String id = receivingOrder();
        makeOverdue(id);
        receipts.reconcile(id);
        orders.addPurchaseOrderItem(id, itemRequest(B));

        receipts.confirm(sent(id).get(0));
        assertThat(status(id)).isEqualTo("PENDING");
        assertThat(lastError(id)).startsWith("Inventory posted a different receipt");

        receive(id, line(A, "LOT-1", null), line(B, "LOT-1", null));
        receipts.confirm(sent(id).get(0));
        assertThat(orders.findPurchaseOrderById(id).isReceiptOverdue()).isTrue();
        when(inventory.findReceipt(id)).thenReturn(Optional.of(sent(id).get(0)));
        assertThatThrownBy(() -> receipts.reconcile(id)).hasMessage("receipt.differentPosted");
        assertThat(status(id)).isEqualTo("RECEIVING");
    }

    private String receivingOrder() {
        String id = newOrder(A);
        receive(id, line(A, "LOT-1", null));
        return id;
    }

    private PurchaseOrderResponse receive(String id, ReceiveItemRequest... lines) {
        return receipts.receive(new ReceivePurchaseOrderCommand(id, List.of(lines), RECEIVER));
    }

    private static ReceiveItemRequest line(String productId, String lotNumber, LocalDate expiryDate) {
        ReceiveItemRequest line = new ReceiveItemRequest();
        line.setProductId(productId);
        line.setLotNumber(lotNumber);
        line.setExpiryDate(expiryDate);
        return line;
    }

    private String newOrder(String... productIds) {
        SupplierEntity supplier = new SupplierEntity();
        supplier.setName("Receipt supplier");
        PurchaseOrderRequest request = new PurchaseOrderRequest();
        request.setSupplierId(supplierRepository.save(supplier).getId());
        request.setWarehouseId("warehouse-1");
        Arrays.stream(productIds).map(PurchaseOrderReceiptServiceTest::itemRequest).forEach(request.getItems()::add);
        return orders.createPurchaseOrder(request, null).getId();
    }

    private static PurchaseOrderItemRequest itemRequest(String productId) {
        PurchaseOrderItemRequest item = new PurchaseOrderItemRequest();
        item.setProductId(productId);
        item.setQuantity(5);
        item.setUnitCost(BigDecimal.ONE);
        return item;
    }

    private String status(String id) {
        return orders.findPurchaseOrderById(id).getStatus();
    }

    private String lastError(String id) {
        return orders.findPurchaseOrderById(id).getLastError();
    }

    /** Receipts of this order in the outbox, oldest first. */
    private List<InboundReceipt> sent(String id) {
        return messages.findAll().stream()
                .filter(message -> message.getType().equals("receipt.requested"))
                .sorted(Comparator.comparing(OutboxMessageEntity::getCreatedAt))
                .map(message -> json.readValue(message.getPayload(), InboundReceipt.class))
                .filter(receipt -> receipt.orderId().equals(id))
                .toList();
    }

    private void makeOverdue(String id) {
        jdbc.update("UPDATE purchase_orders SET receipt_due_at = ? WHERE id = ?", LocalDateTime.now().minusSeconds(1), id);
    }
}

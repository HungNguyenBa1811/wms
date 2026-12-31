package com.hung.wms.purchaseorder.service;

import com.hung.wms.common.exception.AppException;
import com.hung.wms.common.exception.InvalidStateException;
import com.hung.wms.common.exception.LotExpiryMismatchException;
import com.hung.wms.common.security.AuthenticatedUser;
import com.hung.wms.purchaseorder.client.CatalogClient;
import com.hung.wms.purchaseorder.client.InventoryClient;
import com.hung.wms.purchaseorder.dto.internal.InboundReceipt;
import com.hung.wms.purchaseorder.dto.internal.ReceivePurchaseOrderCommand;
import com.hung.wms.purchaseorder.dto.request.PurchaseOrderItemRequest;
import com.hung.wms.purchaseorder.dto.request.PurchaseOrderRequest;
import com.hung.wms.purchaseorder.dto.request.ReceiveItemRequest;
import com.hung.wms.purchaseorder.dto.response.PurchaseOrderResponse;
import com.hung.wms.purchaseorder.repository.PurchaseOrderRepository;
import com.hung.wms.supplier.entity.SupplierEntity;
import com.hung.wms.supplier.repository.SupplierRepository;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.quartz.CronTrigger;
import org.quartz.Scheduler;
import org.quartz.TriggerKey;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;
import static org.mockito.AdditionalAnswers.returnsFirstArg;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anySet;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@SpringBootTest
@ActiveProfiles("test")
@DisplayName("Tự gửi lại phiếu nhận hàng")
class ReceiptRetryTest {
    private static final AuthenticatedUser RECEIVER = new AuthenticatedUser("user-1", "staff", "STAFF");
    private static final AppException UNAVAILABLE =
            new AppException(HttpStatus.SERVICE_UNAVAILABLE, "service.unavailable", "Inventory");

    @Autowired
    private PurchaseOrderService orders;
    @Autowired
    private PurchaseOrderRepository orderRepository;
    @Autowired
    private SupplierRepository supplierRepository;
    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private Scheduler scheduler;
    @MockitoBean
    private CatalogClient catalog;
    @MockitoBean
    private InventoryClient inventory;

    @BeforeEach
    void stubClients() {
        LocaleContextHolder.setLocale(Locale.ENGLISH);
        when(inventory.activeWarehouse(anyString())).thenReturn(true);
        when(catalog.activeIds(anySet())).thenAnswer(returnsFirstArg());
        doThrow(UNAVAILABLE).when(inventory).receive(any());
    }

    @AfterEach
    void clean() {
        LocaleContextHolder.resetLocaleContext();
        orderRepository.deleteAll();
        supplierRepository.deleteAll();
    }

    @Test
    @DisplayName("chưa đến hạn thì không gửi, vì request gốc có thể còn đang chạy")
    void waitsForTheFirstDelay() {
        String id = unconfirmedOrder();
        assertNextRetryIn(id, Duration.ofMinutes(1));
        assertThat(orders.findPurchaseOrderById(id).getLastError()).isEqualTo("Inventory service is unavailable");

        orders.retryDueReceipts();

        verify(inventory, times(1)).receive(any());
    }

    @Test
    @DisplayName("đến hạn: gửi lại đúng phiếu cũ, PO thành RECEIVED và giữ người nhận gốc")
    void resendsTheSavedReceipt() {
        String id = unconfirmedOrder();
        doNothing().when(inventory).receive(any());

        makeDue(id);
        orders.retryDueReceipts();

        PurchaseOrderResponse order = orders.findPurchaseOrderById(id);
        assertThat(order.getStatus()).isEqualTo("RECEIVED");
        assertThat(order.getReceivedBy().getUsername()).isEqualTo("staff");
        assertThat(order.getNextRetryAt()).isNull();
        assertThat(order.getLastError()).isNull();
        ArgumentCaptor<InboundReceipt> sent = ArgumentCaptor.forClass(InboundReceipt.class);
        verify(inventory, times(2)).receive(sent.capture());
        assertThat(sent.getAllValues().get(1)).isEqualTo(sent.getAllValues().get(0));
    }

    @Test
    @DisplayName("lỗi 5 lần: giãn cách tăng gấp đôi, dừng hẳn, vẫn gửi lại bằng tay được")
    void stopsAfterFiveAttempts() {
        String id = unconfirmedOrder();
        for (int minutes : new int[]{2, 4, 8, 16}) {
            makeDue(id);
            orders.retryDueReceipts();
            assertNextRetryIn(id, Duration.ofMinutes(minutes));
        }
        makeDue(id);
        orders.retryDueReceipts();
        assertNextRetryIn(id, Duration.ofMinutes(1));
        makeDue(id);
        orders.retryDueReceipts();
        orders.retryDueReceipts();

        PurchaseOrderResponse order = orders.findPurchaseOrderById(id);
        assertThat(order.getStatus()).isEqualTo("RECEIVING");
        assertThat(order.getRetryCount()).isEqualTo(5);
        assertThat(order.getNextRetryAt()).isNull();
        assertThat(order.getLastError()).isEqualTo("Inventory service is unavailable");
        verify(inventory, times(6)).receive(any());

        doNothing().when(inventory).receive(any());
        assertThat(orders.retryReceipt(id, RECEIVER).getStatus()).isEqualTo("RECEIVED");
    }

    @Test
    @DisplayName("lệch hạn của lô: về PENDING kèm lý do, không thử tiếp")
    void returnsRejectedLotToTheUser() {
        String id = unconfirmedOrder();
        doThrow(new LotExpiryMismatchException("LOT-1", "product-1", Map.of()))
                .when(inventory).receive(any());

        makeDue(id);
        orders.retryDueReceipts();
        orders.retryDueReceipts();

        PurchaseOrderResponse order = orders.findPurchaseOrderById(id);
        assertThat(order.getStatus()).isEqualTo("PENDING");
        assertThat(order.getLastError()).isEqualTo("Lot LOT-1 of product product-1 already exists with a different expiry date");
        assertThat(order.getNextRetryAt()).isNull();
        verify(inventory, times(2)).receive(any());
    }

    @Test
    @DisplayName("lastError theo ngôn ngữ của người đọc, câu đã lưu từ trước thì giữ nguyên")
    void translatesTheSavedError() {
        String id = unconfirmedOrder();
        LocaleContextHolder.setLocale(Locale.forLanguageTag("vi"));
        assertThat(orders.findPurchaseOrderById(id).getLastError()).isEqualTo("Dịch vụ Inventory hiện không phản hồi");

        jdbc.update("update purchase_orders set last_error = ? where id = ?", "Inventory service is unavailable", id);
        assertThat(orders.findPurchaseOrderById(id).getLastError()).isEqualTo("Inventory service is unavailable");
    }

    @Test
    @DisplayName("một PO lỗi không chặn PO khác")
    void continuesAfterAFailure() {
        String broken = unconfirmedOrder();
        String healthy = unconfirmedOrder();
        doNothing().when(inventory).receive(argThat(receipt -> receipt.orderId().equals(healthy)));

        makeDue(broken);
        makeDue(healthy);
        orders.retryDueReceipts();

        assertThat(orders.findPurchaseOrderById(broken).getStatus()).isEqualTo("RECEIVING");
        assertThat(orders.findPurchaseOrderById(healthy).getStatus()).isEqualTo("RECEIVED");
    }

    @Test
    @DisplayName("đối soát: Inventory đã ghi kho -> RECEIVED, không gửi lại phiếu")
    void reconcileConfirmsAPostedReceipt() {
        String id = unconfirmedOrder();
        stopRetrying(id);
        when(inventory.receiptPosted(any())).thenReturn(true);

        PurchaseOrderResponse order = orders.reconcileReceipt(id);

        assertThat(order.getStatus()).isEqualTo("RECEIVED");
        assertThat(order.getReceivedBy().getUsername()).isEqualTo("staff");
        verify(inventory, times(1)).receive(any());
    }

    @Test
    void reconciliationCannotConfirmALateReceiptForAnotherLot() {
        String id = unconfirmedOrder();
        stopRetrying(id);
        orders.reconcileReceipt(id);
        assertThatThrownBy(() -> receive(id, "LOT-2")).isSameAs(UNAVAILABLE);
        stopRetrying(id);
        var replacement = new InboundReceipt(id, "warehouse-1", "user-1", "staff",
                List.of(new InboundReceipt.LotReceipt("product-1", "LOT-2", null, 5)));
        when(inventory.receiptPosted(replacement)).thenThrow(new InvalidStateException("receipt.differentPosted"));

        assertThatThrownBy(() -> orders.reconcileReceipt(id)).isInstanceOf(InvalidStateException.class)
                .hasMessage("receipt.differentPosted");
        assertThat(orders.findPurchaseOrderById(id).getStatus()).isEqualTo("RECEIVING");
        assertThat(orders.findPurchaseOrderById(id).getNextRetryAt()).isNull();
        assertThatThrownBy(() -> receive(id, "LOT-1")).isInstanceOf(InvalidStateException.class);
    }

    @Test
    @DisplayName("đối soát: Inventory chưa ghi kho -> PENDING kèm lý do, nhận lại được với lô khác")
    void reconcileReopensAnUnpostedReceipt() {
        String id = unconfirmedOrder();
        stopRetrying(id);

        PurchaseOrderResponse order = orders.reconcileReceipt(id);

        assertThat(order.getStatus()).isEqualTo("PENDING");
        assertThat(order.getLastError()).isEqualTo("Inventory service is unavailable");
        doNothing().when(inventory).receive(any());
        assertThat(receive(id, "LOT-2").getStatus()).isEqualTo("RECEIVED");
    }

    @Test
    @DisplayName("đối soát bị từ chối khi phiếu còn đang được gửi, kể cả khi người nhận vừa gửi tay")
    void reconcileWaitsForAttemptsInProgress() {
        String id = unconfirmedOrder();
        assertThatThrownBy(() -> orders.reconcileReceipt(id)).isInstanceOf(InvalidStateException.class);

        stopRetrying(id);
        assertThatThrownBy(() -> orders.retryReceipt(id, RECEIVER)).isSameAs(UNAVAILABLE);
        assertThatThrownBy(() -> orders.reconcileReceipt(id)).isInstanceOf(InvalidStateException.class);

        // The receiver sends it again while Inventory is being asked
        stopRetrying(id);
        when(inventory.receiptPosted(any())).thenAnswer(call -> {
            assertThatThrownBy(() -> orders.retryReceipt(id, RECEIVER)).isSameAs(UNAVAILABLE);
            return false;
        });
        assertThatThrownBy(() -> orders.reconcileReceipt(id)).isInstanceOf(InvalidStateException.class);
        assertThat(orders.findPurchaseOrderById(id).getStatus()).isEqualTo("RECEIVING");
    }

    @Test
    void staleReconciliationCannotReopenAReplacementReceipt() {
        String id = unconfirmedOrder();
        stopRetrying(id);
        when(inventory.receiptPosted(any())).thenAnswer(call -> {
            // Another request finishes reconciliation while the first response is delayed.
            assertThat(orders.reconcileReceipt(id).getStatus()).isEqualTo("PENDING");
            assertThatThrownBy(() -> receive(id, "LOT-2")).isSameAs(UNAVAILABLE);
            stopRetrying(id);
            return false;
        }).thenReturn(false);

        assertThatThrownBy(() -> orders.reconcileReceipt(id)).isInstanceOf(InvalidStateException.class);
        assertThat(orders.findPurchaseOrderById(id).getStatus()).isEqualTo("RECEIVING");
        doNothing().when(inventory).receive(any());
        assertThat(receive(id, "LOT-2").getStatus()).isEqualTo("RECEIVED");
    }

    @Test
    @DisplayName("số lô được cắt khoảng trắng và viết hoa trước khi gửi")
    void normalizesLotNumbers() {
        doNothing().when(inventory).receive(any());

        receive(newOrder(), "  lot-a1 ");

        verify(inventory).receive(argThat(receipt -> receipt.items().get(0).lotNumber().equals("LOT-A1")));
    }

    @Test
    void schedulerScansEveryThirtySeconds() throws Exception {
        CronTrigger trigger = (CronTrigger) scheduler.getTrigger(TriggerKey.triggerKey("receipt-retry"));
        assertThat(trigger.getCronExpression()).isEqualTo("0/30 * * * * ?");
        assertThat(trigger.getMisfireInstruction()).isEqualTo(CronTrigger.MISFIRE_INSTRUCTION_DO_NOTHING);
    }

    private String unconfirmedOrder() {
        String id = newOrder();
        assertThatThrownBy(() -> receive(id, "LOT-1")).isSameAs(UNAVAILABLE);
        return id;
    }

    private PurchaseOrderResponse receive(String id, String lotNumber) {
        ReceiveItemRequest line = new ReceiveItemRequest();
        line.setProductId("product-1");
        line.setLotNumber(lotNumber);
        return orders.receivePurchaseOrder(new ReceivePurchaseOrderCommand(id, List.of(line), RECEIVER));
    }

    private String newOrder() {
        SupplierEntity supplier = new SupplierEntity();
        supplier.setName("Retry supplier");
        PurchaseOrderItemRequest item = new PurchaseOrderItemRequest();
        item.setProductId("product-1");
        item.setQuantity(5);
        item.setUnitCost(BigDecimal.ONE);
        PurchaseOrderRequest request = new PurchaseOrderRequest();
        request.setSupplierId(supplierRepository.save(supplier).getId());
        request.setWarehouseId("warehouse-1");
        request.getItems().add(item);
        return orders.createPurchaseOrder(request, null).getId();
    }

    private void stopRetrying(String id) {
        jdbc.update("UPDATE purchase_orders SET next_retry_at = NULL WHERE id = ?", id);
    }

    private void makeDue(String id) {
        jdbc.update("UPDATE purchase_orders SET next_retry_at = ? WHERE id = ?", LocalDateTime.now().minusSeconds(1), id);
    }

    private void assertNextRetryIn(String id, Duration delay) {
        assertThat(orders.findPurchaseOrderById(id).getNextRetryAt())
                .isCloseTo(LocalDateTime.now().plus(delay), within(Duration.ofSeconds(20)));
    }
}

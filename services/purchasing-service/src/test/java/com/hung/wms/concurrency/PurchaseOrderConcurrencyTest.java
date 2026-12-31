package com.hung.wms.concurrency;

import com.hung.wms.common.exception.AppException;
import com.hung.wms.common.exception.BadRequestException;
import com.hung.wms.common.exception.InvalidStateException;
import com.hung.wms.common.security.AuthenticatedUser;
import com.hung.wms.purchaseorder.dto.internal.InboundReceipt;
import com.hung.wms.purchaseorder.entity.PurchaseOrderEntity;
import com.hung.wms.purchaseorder.mapper.PurchaseOrderMapper;
import com.hung.wms.supplier.entity.SupplierEntity;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

@DisplayName("Purchase order: receive / add item song song")
class PurchaseOrderConcurrencyTest extends ConcurrencyTestSupport {
    @MockitoSpyBean
    private PurchaseOrderMapper mapper;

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
    @DisplayName("Receive cùng 1 PO: request thứ hai phải chờ lock, sau đó nhận 409, kho chỉ cộng 1 lần")
    void receiveSamePurchaseOrder_secondWaitsForLock_thenInvalidState() {
        String po = newPurchaseOrder(supplier.getId(), warehouse, List.of(itemRequest(product, 5)));

        HeldTransaction first = holdTransaction(() -> receive(po));
        Future<Void> second = async(() -> receive(po));

        assertBlocked(second);
        assertThat(first.commit()).isNull();
        assertThat(outcome(second)).isInstanceOf(InvalidStateException.class);

        assertThat(status(po)).isEqualTo("RECEIVED");
    }

    @Test
    @DisplayName("Receive cùng 1 PO từ 10 thread cùng lúc: đúng 1 thành công, 9 cái còn lại 409")
    void receiveSamePurchaseOrder_manyThreads_onlyOneSucceeds() {
        String po = newPurchaseOrder(supplier.getId(), warehouse, List.of(itemRequest(product, 5)));

        List<Throwable> results = outcomes(runTogether(10, () -> receive(po)));

        assertThat(successCount(results)).isEqualTo(1);
        assertThat(results).filteredOn(r -> r != null).allMatch(r -> r instanceof InvalidStateException);
    }

    @Test
    void lostAcknowledgementLeavesReceiptFrozenUntilRetry() {
        String id = newPurchaseOrder(supplier.getId(), warehouse, List.of(itemRequest(product, 5)));
        doThrow(new AppException(HttpStatus.SERVICE_UNAVAILABLE, "lost ACK"))
                .doNothing().when(inventory).receive(any());
        assertThatThrownBy(() -> receive(id)).hasMessage("lost ACK");
        assertThat(status(id)).isEqualTo("RECEIVING");
        assertThatThrownBy(() -> addItem(id, newProduct(), 1))
                .isInstanceOf(InvalidStateException.class);
        receive(id);
        assertThat(status(id)).isEqualTo("RECEIVED");
    }

    @Test
    @DisplayName("Inventory đã xác nhận nhưng giao dịch cuối rollback: retry gửi lại đúng phiếu đã lưu")
    void failedConfirmationKeepsCommittedReceiptForRetry() {
        String id = newPurchaseOrder(supplier.getId(), warehouse, List.of(itemRequest(product, 5)));
        AuthenticatedUser receiver = new AuthenticatedUser(SEED_USER_ID, SEED_USERNAME, "ADMIN");
        doAnswer(call -> {
            assertThat(TransactionSynchronizationManager.isActualTransactionActive()).isFalse();
            return null;
        }).when(inventory).receive(any());
        // Mapping runs after the acknowledgement, before the final Purchasing transaction commits.
        doThrow(new IllegalStateException("confirmation failed")).doCallRealMethod()
                .when(mapper).toResponse(any(PurchaseOrderEntity.class));

        assertThatThrownBy(() -> receive(id)).hasMessage("confirmation failed");
        assertThat(status(id)).isEqualTo("RECEIVING");
        purchaseOrderService.retryReceipt(id, receiver);

        assertThat(status(id)).isEqualTo("RECEIVED");
        assertThatThrownBy(() -> purchaseOrderService.retryReceipt(id, receiver))
                .isInstanceOf(InvalidStateException.class);
        ArgumentCaptor<InboundReceipt> sent = ArgumentCaptor.forClass(InboundReceipt.class);
        verify(inventory, times(2)).receive(sent.capture());
        assertThat(sent.getAllValues().get(1)).isEqualTo(sent.getAllValues().get(0));
    }

    @Test
    @DisplayName("Hai worker và một người cùng gửi lại 1 PO: worker chỉ gửi 1 lần, PO được nhận đúng 1 lần")
    void workersAndManualRetryOnTheSameOrder() {
        String id = newPurchaseOrder(supplier.getId(), warehouse, List.of(itemRequest(product, 5)));
        AuthenticatedUser receiver = new AuthenticatedUser(SEED_USER_ID, SEED_USERNAME, "ADMIN");
        AtomicInteger calls = new AtomicInteger();
        doAnswer(call -> {
            if (calls.incrementAndGet() == 1) throw new AppException(HttpStatus.SERVICE_UNAVAILABLE, "lost ACK");
            Thread.sleep(500);
            return null;
        }).when(inventory).receive(argThat(receipt -> receipt != null && receipt.orderId().equals(id)));
        assertThatThrownBy(() -> receive(id)).hasMessage("lost ACK");
        transactionTemplate.executeWithoutResult(tx ->
                purchaseOrderRepository.findByIdForUpdate(id).orElseThrow().setNextRetryAt(LocalDateTime.now().minusSeconds(1)));

        List<Throwable> workers = outcomes(runTogether(List.of(
                purchaseOrderService::retryDueReceipts, purchaseOrderService::retryDueReceipts,
                () -> {
                    try {
                        purchaseOrderService.retryReceipt(id, receiver);
                    } catch (InvalidStateException alreadyReceived) {
                        // 409 when a worker confirms first
                    }
                })));

        assertThat(workers).containsOnlyNulls();
        assertThat(status(id)).isEqualTo("RECEIVED");
        assertThat(purchaseOrderService.findPurchaseOrderById(id).getRetryCount()).isLessThanOrEqualTo(1);
        // First request, at most one worker, at most one manual retry
        assertThat(calls.get()).isBetween(2, 3);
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

        verify(inventory).receive(argThat(receipt ->
                receipt.items().size() == 2 && receipt.items().stream()
                        .anyMatch(item -> item.productId().equals(another) && item.quantity() == 7)));
    }
}

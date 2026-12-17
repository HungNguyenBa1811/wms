package com.hung.wms.concurrency;

import com.hung.wms.common.exception.BadRequestException;
import com.hung.wms.common.exception.InvalidStateException;
import com.hung.wms.supplier.entity.SupplierEntity;
import java.util.concurrent.Future;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Purchase order: receive / add item song song")
class PurchaseOrderConcurrencyTest extends ConcurrencyTestSupport {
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
        String po = newPurchaseOrder(supplier.getId(), warehouse, product, 5);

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
        String po = newPurchaseOrder(supplier.getId(), warehouse, product, 5);

        List<Throwable> results = outcomes(runTogether(10, () -> receive(po)));

        assertThat(successCount(results)).isEqualTo(1);
        assertThat(results).filteredOn(r -> r != null).allMatch(r -> r instanceof InvalidStateException);
    }

    @Test
    void lostAcknowledgementLeavesReceiptFrozenUntilRetry() {
        String id = newPurchaseOrder(supplier.getId(), warehouse, product, 5);
        org.mockito.Mockito.doThrow(new com.hung.wms.common.exception.AppException(
                org.springframework.http.HttpStatus.SERVICE_UNAVAILABLE, "lost ACK"))
                .doNothing().when(inventory).receive(org.mockito.ArgumentMatchers.any());
        org.assertj.core.api.Assertions.assertThatThrownBy(() -> receive(id)).hasMessage("lost ACK");
        assertThat(status(id)).isEqualTo("RECEIVING");
        org.assertj.core.api.Assertions.assertThatThrownBy(() -> addItem(id, newProduct(), 1))
                .isInstanceOf(InvalidStateException.class);
        receive(id);
        assertThat(status(id)).isEqualTo("RECEIVED");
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
        String po = newPurchaseOrder(supplier.getId(), warehouse, product, 5);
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
        String po = newPurchaseOrder(supplier.getId(), warehouse, product, 5);
        String another = newProduct();

        HeldTransaction adding = holdTransaction(() -> addItem(po, another, 7));
        Future<Void> receiving = async(() -> receive(po));

        assertBlocked(receiving);
        assertThat(adding.commit()).isNull();
        assertThat(outcome(receiving)).isNull();

        org.mockito.Mockito.verify(inventory).receive(org.mockito.ArgumentMatchers.argThat(receipt ->
                receipt.items().size() == 2 && receipt.items().stream()
                        .anyMatch(item -> item.productId().equals(another) && item.quantity() == 7)));
    }
}

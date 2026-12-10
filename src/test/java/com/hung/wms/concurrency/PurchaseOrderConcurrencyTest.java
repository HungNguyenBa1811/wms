package com.hung.wms.concurrency;

import com.hung.wms.common.exception.BadRequestException;
import com.hung.wms.common.exception.InvalidStateException;
import com.hung.wms.inventory.entity.InventoryLotEntity;
import com.hung.wms.product.entity.ProductEntity;
import com.hung.wms.purchaseorder.dto.request.PurchaseOrderItemRequest;
import com.hung.wms.supplier.entity.SupplierEntity;
import com.hung.wms.warehouse.entity.WarehouseEntity;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.concurrent.Future;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Purchase order: receive / add item song song")
class PurchaseOrderConcurrencyTest extends ConcurrencyTestSupport {
    private WarehouseEntity warehouse;
    private ProductEntity product;
    private SupplierEntity supplier;

    @BeforeEach
    void setUp() {
        // Fresh warehouse + product per test so inventory numbers never mix between tests
        warehouse = newWarehouse();
        product = newProduct();
        supplier = newSupplier();
    }

    // ---------- Receive cùng 1 PO (lock PO) ----------

    @Test
    @DisplayName("Receive cùng 1 PO: request thứ hai phải chờ lock, sau đó nhận 409, kho chỉ cộng 1 lần")
    void receiveSamePurchaseOrder_secondWaitsForLock_thenInvalidState() {
        String po = newPurchaseOrder(supplier.getId(), warehouse.getId(), product.getId(), 5);

        HeldTransaction first = holdTransaction(() -> receive(po));
        Future<Void> second = async(() -> receive(po));

        assertBlocked(second);
        assertThat(first.commit()).isNull();
        assertThat(outcome(second)).isInstanceOf(InvalidStateException.class);

        assertThat(status(po)).isEqualTo("RECEIVED");
        assertThat(inventoryQuantity(warehouse.getId(), product.getId())).isEqualTo(5);
        assertThat(stockMovementCount(warehouse.getId(), product.getId())).isEqualTo(1);
    }

    @Test
    @DisplayName("Receive cùng 1 PO từ 10 thread cùng lúc: đúng 1 thành công, 9 cái còn lại 409")
    void receiveSamePurchaseOrder_manyThreads_onlyOneSucceeds() {
        String po = newPurchaseOrder(supplier.getId(), warehouse.getId(), product.getId(), 5);

        List<Throwable> results = outcomes(runTogether(10, () -> receive(po)));

        assertThat(successCount(results)).isEqualTo(1);
        assertThat(results).filteredOn(r -> r != null).allMatch(r -> r instanceof InvalidStateException);
        assertThat(inventoryQuantity(warehouse.getId(), product.getId())).isEqualTo(5);
        assertThat(stockMovementCount(warehouse.getId(), product.getId())).isEqualTo(1);
    }

    // ---------- Receive nhiều PO khác nhau, cùng warehouse + product (lock inventory) ----------

    @Test
    @DisplayName("Receive 2 PO khác nhau cùng warehouse + product (inventory đã có): PO thứ hai chờ lock inventory, không mất số")
    void receiveDifferentPurchaseOrders_existingInventory_secondWaitsForInventoryLock() {
        receive(newPurchaseOrder(supplier.getId(), warehouse.getId(), product.getId(), 1));
        String poA = newPurchaseOrder(supplier.getId(), warehouse.getId(), product.getId(), 10);
        String poB = newPurchaseOrder(supplier.getId(), warehouse.getId(), product.getId(), 20);

        HeldTransaction first = holdTransaction(() -> receive(poA));
        Future<Void> second = async(() -> receive(poB));

        assertBlocked(second);
        assertThat(first.commit()).isNull();
        assertThat(outcome(second)).isNull();

        assertThat(inventoryRowCount(warehouse.getId(), product.getId())).isEqualTo(1);
        assertThat(inventoryQuantity(warehouse.getId(), product.getId())).isEqualTo(1 + 10 + 20);
        assertThat(stockMovementCount(warehouse.getId(), product.getId())).isEqualTo(3);
        assertLotsMatchInventory(warehouse.getId(), product.getId());
    }

    @Test
    @DisplayName("Receive 8 PO khác nhau cùng lúc (inventory đã có): tồn kho = tổng, không lost update")
    void receiveDifferentPurchaseOrders_existingInventory_manyThreads_noLostUpdate() {
        receive(newPurchaseOrder(supplier.getId(), warehouse.getId(), product.getId(), 1));
        int threads = 8;
        List<Runnable> receives = new ArrayList<>();
        int expected = 1;
        for (int i = 1; i <= threads; i++) {
            String po = newPurchaseOrder(supplier.getId(), warehouse.getId(), product.getId(), i);
            receives.add(() -> receive(po));
            expected += i;
        }

        List<Throwable> results = outcomes(runTogether(receives));
        assertThat(results).containsOnlyNulls();
        assertThat(inventoryQuantity(warehouse.getId(), product.getId())).isEqualTo(expected);
        assertThat(stockMovementCount(warehouse.getId(), product.getId())).isEqualTo(1 + threads);
        assertLotsMatchInventory(warehouse.getId(), product.getId());
    }

    // ---------- Receive khi inventory chưa có (upsert, CHECKLIST mục 1) ----------

    @Test
    @DisplayName("Receive 2 PO khác nhau khi inventory chưa có: PO thứ hai chờ lock dòng vừa INSERT, cả hai thành công, tồn kho = tổng")
    void receiveDifferentPurchaseOrders_inventoryNotCreatedYet_secondWaitsThenBothSucceed() {
        String poA = newPurchaseOrder(supplier.getId(), warehouse.getId(), product.getId(), 10);
        String poB = newPurchaseOrder(supplier.getId(), warehouse.getId(), product.getId(), 20);

        HeldTransaction first = holdTransaction(() -> receive(poA));
        Future<Void> second = async(() -> receive(poB));

        // Before the fix: B found no row to lock, INSERTed too and failed on uk_inventory_warehouse_product (500).
        // Now B's INSERT ... ON DUPLICATE KEY UPDATE hits A's uncommitted row and waits for A
        assertBlocked(second);
        assertThat(first.commit()).as("first receive").isNull();
        assertThat(outcome(second)).as("second receive").isNull();

        assertThat(inventoryRowCount(warehouse.getId(), product.getId())).isEqualTo(1);
        assertThat(inventoryQuantity(warehouse.getId(), product.getId())).isEqualTo(30);
        assertThat(stockMovementCount(warehouse.getId(), product.getId())).isEqualTo(2);
    }

    @Test
    @DisplayName("Receive 8 PO khác nhau cùng lúc khi inventory chưa có: tất cả thành công, đúng 1 dòng inventory, tồn kho = tổng")
    void receiveDifferentPurchaseOrders_inventoryNotCreatedYet_manyThreads_allSucceed() {
        int threads = 8;
        List<Runnable> receives = new ArrayList<>();
        int expected = 0;
        for (int i = 1; i <= threads; i++) {
            String po = newPurchaseOrder(supplier.getId(), warehouse.getId(), product.getId(), i);
            receives.add(() -> receive(po));
            expected += i;
        }

        List<Throwable> results = outcomes(runTogether(receives));

        assertThat(results).containsOnlyNulls();
        assertThat(inventoryRowCount(warehouse.getId(), product.getId())).isEqualTo(1);
        assertThat(inventoryQuantity(warehouse.getId(), product.getId())).isEqualTo(expected);
        assertThat(stockMovementCount(warehouse.getId(), product.getId())).isEqualTo(threads);
        assertLotsMatchInventory(warehouse.getId(), product.getId());
    }

    @Test
    @DisplayName("Receive 8 PO nhiều product, item nhập theo thứ tự ngược nhau, inventory chưa có: không deadlock, tồn kho từng product = tổng")
    void receiveMultiProductPurchaseOrders_oppositeItemOrder_noDeadlock() {
        List<ProductEntity> products = List.of(product, newProduct(), newProduct());
        int threads = 8;
        List<Runnable> receives = new ArrayList<>();
        for (int i = 0; i < threads; i++) {
            List<ProductEntity> order = new ArrayList<>(products);
            // Half of the POs list the products in reverse order: locking must not follow the item order
            if (i % 2 == 1) Collections.reverse(order);
            List<PurchaseOrderItemRequest> items = new ArrayList<>();
            order.forEach(p -> items.add(itemRequest(p.getId(), 2)));
            String po = newPurchaseOrder(supplier.getId(), warehouse.getId(), items);
            receives.add(() -> receive(po));
        }

        List<Throwable> results = outcomes(runTogether(receives));

        assertThat(results).containsOnlyNulls();
        for (ProductEntity p : products) {
            assertThat(inventoryRowCount(warehouse.getId(), p.getId())).isEqualTo(1);
            assertThat(inventoryQuantity(warehouse.getId(), p.getId())).isEqualTo(2 * threads);
            assertThat(stockMovementCount(warehouse.getId(), p.getId())).isEqualTo(threads);
            assertLotsMatchInventory(warehouse.getId(), p.getId());
        }
    }

    // ---------- Receive vào cùng 1 lô (upsert inventory_lots) ----------

    @Test
    @DisplayName("2 PO nhận vào cùng 1 lô chưa có: PO thứ hai chờ lock rồi cộng vào lô, đúng 1 dòng lô, số lượng = tổng")
    void receiveSameNewLot_secondWaits_thenAddsToSameLot() {
        LocalDate expiry = LocalDate.now().plusMonths(6);
        String poA = newPurchaseOrder(supplier.getId(), warehouse.getId(), product.getId(), 10);
        String poB = newPurchaseOrder(supplier.getId(), warehouse.getId(), product.getId(), 20);

        HeldTransaction first = holdTransaction(() -> receive(poA, "LOT-SHARED", expiry));
        Future<Void> second = async(() -> receive(poB, "LOT-SHARED", expiry));

        assertBlocked(second);
        assertThat(first.commit()).isNull();
        assertThat(outcome(second)).isNull();

        List<InventoryLotEntity> lots = lots(warehouse.getId(), product.getId());
        assertThat(lots).hasSize(1);
        assertThat(lots.get(0).getQuantity()).isEqualTo(30);
        assertThat(lots.get(0).getExpiryDate()).isEqualTo(expiry);
        assertLotsMatchInventory(warehouse.getId(), product.getId());
    }

    @Test
    @DisplayName("2 PO cùng mã lô nhưng khác hạn sử dụng: PO sau chờ lock rồi bị 409, rollback toàn bộ, PO vẫn PENDING")
    void receiveSameLotDifferentExpiry_secondGetsInvalidState_andRollsBack() {
        LocalDate expiry = LocalDate.now().plusMonths(6);
        String poA = newPurchaseOrder(supplier.getId(), warehouse.getId(), product.getId(), 10);
        String poB = newPurchaseOrder(supplier.getId(), warehouse.getId(), product.getId(), 20);

        HeldTransaction first = holdTransaction(() -> receive(poA, "LOT-CLASH", expiry));
        Future<Void> second = async(() -> receive(poB, "LOT-CLASH", expiry.plusDays(1)));

        assertBlocked(second);
        assertThat(first.commit()).isNull();
        assertThat(outcome(second)).isInstanceOf(InvalidStateException.class);

        assertThat(status(poB)).isEqualTo("PENDING");
        assertThat(inventoryQuantity(warehouse.getId(), product.getId())).isEqualTo(10);
        assertThat(stockMovementCount(warehouse.getId(), product.getId())).isEqualTo(1);
        List<InventoryLotEntity> lots = lots(warehouse.getId(), product.getId());
        assertThat(lots).hasSize(1);
        assertThat(lots.get(0).getQuantity()).isEqualTo(10);
        assertThat(lots.get(0).getExpiryDate()).isEqualTo(expiry);
    }

    @Test
    @DisplayName("8 PO nhận vào cùng 1 lô chưa có, cùng lúc: tất cả thành công, đúng 1 dòng lô, không deadlock")
    void receiveSameNewLot_manyThreads_oneLotRow() {
        int threads = 8;
        List<Runnable> receives = new ArrayList<>();
        int expected = 0;
        for (int i = 1; i <= threads; i++) {
            String po = newPurchaseOrder(supplier.getId(), warehouse.getId(), product.getId(), i);
            receives.add(() -> receive(po, "LOT-MANY", null));
            expected += i;
        }

        List<Throwable> results = outcomes(runTogether(receives));

        assertThat(results).containsOnlyNulls();
        List<InventoryLotEntity> lots = lots(warehouse.getId(), product.getId());
        assertThat(lots).hasSize(1);
        assertThat(lots.get(0).getQuantity()).isEqualTo(expected);
        assertLotsMatchInventory(warehouse.getId(), product.getId());
    }

    // ---------- Add item (lock PO + check trùng product) ----------

    @Test
    @DisplayName("Add cùng 1 product vào cùng 1 PO: request thứ hai chờ lock rồi bị 400 trùng product")
    void addSameProductToSamePurchaseOrder_secondWaitsForLock_thenDuplicate() {
        String po = newEmptyPurchaseOrder(supplier.getId(), warehouse.getId());

        HeldTransaction first = holdTransaction(() -> addItem(po, product.getId(), 3));
        Future<Void> second = async(() -> addItem(po, product.getId(), 4));

        assertBlocked(second);
        assertThat(first.commit()).isNull();
        assertThat(outcome(second)).isInstanceOf(BadRequestException.class);
        assertThat(itemCount(po)).isEqualTo(1);
    }

    @Test
    @DisplayName("Add cùng 1 product vào cùng 1 PO từ 8 thread: PO chỉ có 1 item")
    void addSameProductToSamePurchaseOrder_manyThreads_onlyOneItem() {
        String po = newEmptyPurchaseOrder(supplier.getId(), warehouse.getId());

        List<Throwable> results = outcomes(runTogether(8, () -> addItem(po, product.getId(), 3)));

        assertThat(successCount(results)).isEqualTo(1);
        assertThat(results).filteredOn(r -> r != null).allMatch(r -> r instanceof BadRequestException);
        assertThat(itemCount(po)).isEqualTo(1);
    }

    // ---------- Add item vs receive trên cùng PO ----------

    @Test
    @DisplayName("Receive đang chạy thì add item: add item chờ lock rồi bị 409, không có item lọt vào PO đã RECEIVED")
    void receiveThenAddItem_addItemWaits_thenInvalidState() {
        String po = newPurchaseOrder(supplier.getId(), warehouse.getId(), product.getId(), 5);
        ProductEntity another = newProduct();

        HeldTransaction receiving = holdTransaction(() -> receive(po));
        Future<Void> adding = async(() -> addItem(po, another.getId(), 7));

        assertBlocked(adding);
        assertThat(receiving.commit()).isNull();
        assertThat(outcome(adding)).isInstanceOf(InvalidStateException.class);

        assertThat(itemCount(po)).isEqualTo(1);
        assertThat(inventoryQuantity(warehouse.getId(), another.getId())).isZero();
    }

    @Test
    @DisplayName("Add item đang chạy thì receive: receive chờ lock rồi nhập kho cả item vừa thêm")
    void addItemThenReceive_receiveWaits_thenIncludesNewItem() {
        String po = newPurchaseOrder(supplier.getId(), warehouse.getId(), product.getId(), 5);
        ProductEntity another = newProduct();

        HeldTransaction adding = holdTransaction(() -> addItem(po, another.getId(), 7));
        Future<Void> receiving = async(() -> receive(po));

        assertBlocked(receiving);
        assertThat(adding.commit()).isNull();
        assertThat(outcome(receiving)).isNull();

        assertThat(inventoryQuantity(warehouse.getId(), product.getId())).isEqualTo(5);
        assertThat(inventoryQuantity(warehouse.getId(), another.getId())).isEqualTo(7);
        assertLotsMatchInventory(warehouse.getId(), another.getId());
    }
}

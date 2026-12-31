package com.hung.wms.concurrency;

import com.hung.wms.common.exception.InvalidStateException;
import com.hung.wms.inventory.dto.internal.InboundReceipt;
import com.hung.wms.inventory.dto.internal.LotReceipt;
import com.hung.wms.inventory.entity.InventoryLotEntity;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.Map;
import com.hung.wms.warehouse.entity.WarehouseEntity;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

@DisplayName("Inventory: nhận hàng và thử lại đồng thời")
class InventoryConcurrencyTest extends ConcurrencyTestSupport {
    private WarehouseEntity warehouse;
    private String product;
    private final Map<String, List<LotReceipt>> orders = new ConcurrentHashMap<>();

    @BeforeEach
    void setUp() {
        // Fresh warehouse + product per test so inventory numbers never mix between tests
        warehouse = newWarehouse();
        product = newProduct();
    }

    @Test
    void concurrentRetriesApplyReceiptOnce() {
        String id = newReceipt(product, 5);
        assertThat(outcomes(runTogether(8, () -> receive(id)))).containsOnlyNulls();
        assertThat(inventoryQuantity(warehouse.getId(), product)).isEqualTo(5);
        assertThat(stockMovementCount(warehouse.getId(), product)).isEqualTo(1);
        assertLotsMatchInventory(warehouse.getId(), product);
        org.assertj.core.api.Assertions.assertThatThrownBy(() -> receive(id, "OTHER", null))
                .isInstanceOf(InvalidStateException.class);
        assertThat(inventoryQuantity(warehouse.getId(), product)).isEqualTo(5);
    }

    @Test
    void deleteWarehouseBlocksConcurrentValidation() {
        HeldTransaction deleting = holdTransaction(() -> warehouseService.deleteWarehouseById(warehouse.getId()));
        var checking = async(() -> transactionTemplate.execute(tx ->
                warehouseRepository.findByIdAndIsDeletedFalseForShare(warehouse.getId())));
        assertBlocked(checking);
        assertThat(deleting.commit()).isNull();
        assertThat(checking).succeedsWithin(java.time.Duration.ofSeconds(5)).isEqualTo(java.util.Optional.empty());
    }

    // ---------- Receive nhiều PO khác nhau, cùng warehouse + product (lock lot) ----------

    @Test
    @DisplayName("Receive 2 PO khác nhau cùng warehouse + product (inventory đã có): PO thứ hai chờ lock lot, không mất số")
    void receiveDifferentPurchaseOrders_existingInventory_secondWaitsForSameLot() {
        receive(newReceipt(product, 1), "SHARED", null);
        String poA = newReceipt(product, 10);
        String poB = newReceipt(product, 20);

        HeldTransaction first = holdTransaction(() -> receive(poA, "SHARED", null));
        Future<Void> second = async(() -> receive(poB, "SHARED", null));

        assertBlocked(second);
        assertThat(first.commit()).isNull();
        assertThat(outcome(second)).isNull();

        assertThat(inventoryRowCount(warehouse.getId(), product)).isEqualTo(1);
        assertThat(inventoryQuantity(warehouse.getId(), product)).isEqualTo(1 + 10 + 20);
        assertThat(stockMovementCount(warehouse.getId(), product)).isEqualTo(3);
        assertLotsMatchInventory(warehouse.getId(), product);
    }

    @Test
    @DisplayName("Receive 8 PO khác nhau cùng lúc (inventory đã có): tồn kho = tổng, không lost update")
    void receiveDifferentPurchaseOrders_existingInventory_manyThreads_noLostUpdate() {
        receive(newReceipt(product, 1));
        int threads = 8;
        List<Runnable> receives = new ArrayList<>();
        int expected = 1;
        for (int i = 1; i <= threads; i++) {
            String po = newReceipt(product, i);
            receives.add(() -> receive(po));
            expected += i;
        }

        List<Throwable> results = outcomes(runTogether(receives));
        assertThat(results).containsOnlyNulls();
        assertThat(inventoryQuantity(warehouse.getId(), product)).isEqualTo(expected);
        assertThat(stockMovementCount(warehouse.getId(), product)).isEqualTo(1 + threads);
        assertLotsMatchInventory(warehouse.getId(), product);
    }

    // ---------- Receive khi inventory chưa có (upsert, CHECKLIST mục 1) ----------

    @Test
    @DisplayName("Two distinct lots of one product can commit independently")
    void differentLotsDoNotWaitForATotalRow() {
        String poA = newReceipt(product, 10);
        String poB = newReceipt(product, 20);

        HeldTransaction first = holdTransaction(() -> receive(poA));
        Future<Void> second = async(() -> receive(poB));
        assertThat(outcome(second)).isNull();
        assertThat(first.commit()).isNull();
        assertThat(lots(warehouse.getId(), product)).hasSize(2);
        assertThat(inventoryRowCount(warehouse.getId(), product)).isEqualTo(1);
        assertThat(inventoryQuantity(warehouse.getId(), product)).isEqualTo(30);
        assertThat(stockMovementCount(warehouse.getId(), product)).isEqualTo(2);
    }

    @Test
    @DisplayName("Eight distinct lots produce one aggregate per warehouse and product")
    void receiveDifferentPurchaseOrders_inventoryNotCreatedYet_manyThreads_allSucceed() {
        int threads = 8;
        List<Runnable> receives = new ArrayList<>();
        int expected = 0;
        for (int i = 1; i <= threads; i++) {
            String po = newReceipt(product, i);
            receives.add(() -> receive(po));
            expected += i;
        }

        List<Throwable> results = outcomes(runTogether(receives));

        assertThat(results).containsOnlyNulls();
        assertThat(inventoryRowCount(warehouse.getId(), product)).isEqualTo(1);
        assertThat(inventoryQuantity(warehouse.getId(), product)).isEqualTo(expected);
        assertThat(stockMovementCount(warehouse.getId(), product)).isEqualTo(threads);
        assertLotsMatchInventory(warehouse.getId(), product);
    }

    @Test
    @DisplayName("Receive 8 PO nhiều product, item nhập theo thứ tự ngược nhau, inventory chưa có: không deadlock, tồn kho từng product = tổng")
    void receiveMultiProductPurchaseOrders_oppositeItemOrder_noDeadlock() {
        List<String> products = List.of(product, newProduct(), newProduct());
        int threads = 8;
        List<Runnable> receives = new ArrayList<>();
        for (int i = 0; i < threads; i++) {
            List<String> order = new ArrayList<>(products);
            // Half of the POs list the products in reverse order: locking must not follow the item order
            if (i % 2 == 1) Collections.reverse(order);
            List<LotReceipt> items = new ArrayList<>();
            order.forEach(p -> items.add(new LotReceipt(p, "LOT", null, 2)));
            String po = newReceipt(items);
            receives.add(() -> receive(po));
        }

        List<Throwable> results = outcomes(runTogether(receives));

        assertThat(results).containsOnlyNulls();
        for (String p : products) {
            assertThat(inventoryRowCount(warehouse.getId(), p)).isEqualTo(1);
            assertThat(inventoryQuantity(warehouse.getId(), p)).isEqualTo(2 * threads);
            assertThat(stockMovementCount(warehouse.getId(), p)).isEqualTo(threads);
            assertLotsMatchInventory(warehouse.getId(), p);
        }
    }

    // ---------- Receive vào cùng 1 lô (upsert inventory) ----------

    @Test
    @DisplayName("2 PO nhận vào cùng 1 lô chưa có: PO thứ hai chờ lock rồi cộng vào lô, đúng 1 dòng lô, số lượng = tổng")
    void receiveSameNewLot_secondWaits_thenAddsToSameLot() {
        LocalDate expiry = LocalDate.now().plusMonths(6);
        String poA = newReceipt(product, 10);
        String poB = newReceipt(product, 20);

        HeldTransaction first = holdTransaction(() -> receive(poA, "LOT-SHARED", expiry));
        Future<Void> second = async(() -> receive(poB, "LOT-SHARED", expiry));

        assertBlocked(second);
        assertThat(first.commit()).isNull();
        assertThat(outcome(second)).isNull();

        List<InventoryLotEntity> lots = lots(warehouse.getId(), product);
        assertThat(lots).hasSize(1);
        assertThat(lots.get(0).getQuantity()).isEqualTo(30);
        assertThat(lots.get(0).getExpiryDate()).isEqualTo(expiry);
        assertLotsMatchInventory(warehouse.getId(), product);
    }

    @Test
    @DisplayName("2 PO cùng mã lô nhưng khác hạn sử dụng: PO sau chờ lock rồi bị 409, rollback toàn bộ")
    void receiveSameLotDifferentExpiry_secondGetsInvalidState_andRollsBack() {
        LocalDate expiry = LocalDate.now().plusMonths(6);
        String poA = newReceipt(product, 10);
        String poB = newReceipt(product, 20);

        HeldTransaction first = holdTransaction(() -> receive(poA, "LOT-CLASH", expiry));
        Future<Void> second = async(() -> receive(poB, "LOT-CLASH", expiry.plusDays(1)));

        assertBlocked(second);
        assertThat(first.commit()).isNull();
        assertThat(outcome(second)).isInstanceOf(InvalidStateException.class);

        assertThat(inventoryRowCount(warehouse.getId(), product)).isEqualTo(1);
        assertThat(inventoryQuantity(warehouse.getId(), product)).isEqualTo(10);
        assertThat(stockMovementCount(warehouse.getId(), product)).isEqualTo(1);
        List<InventoryLotEntity> lots = lots(warehouse.getId(), product);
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
            String po = newReceipt(product, i);
            receives.add(() -> receive(po, "LOT-MANY", null));
            expected += i;
        }

        List<Throwable> results = outcomes(runTogether(receives));

        assertThat(results).containsOnlyNulls();
        List<InventoryLotEntity> lots = lots(warehouse.getId(), product);
        assertThat(lots).hasSize(1);
        assertThat(lots.get(0).getQuantity()).isEqualTo(expected);
        assertLotsMatchInventory(warehouse.getId(), product);
    }

    @Test
    @DisplayName("Số lô được so sánh chính xác như Java: khác dấu hoặc khác hoa thường là lô khác, không lỗi 500")
    void lotNumbersAreComparedExactly() {
        LocalDate expiry = LocalDate.of(2030, 1, 1);
        for (String lot : List.of("LO-A", "LÔ-A", "lo-a")) receive(newReceipt(product, 5), lot, expiry);

        assertThat(lots(warehouse.getId(), product)).extracting(InventoryLotEntity::getLotNumber, InventoryLotEntity::getQuantity)
                .containsExactlyInAnyOrder(tuple("LO-A", 5), tuple("LÔ-A", 5), tuple("lo-a", 5));
    }

    @Test
    @DisplayName("Hỏi phiếu đã ghi kho chưa: chờ phiếu đang ghi dở rồi mới trả lời")
    void postedCheckWaitsForAReceiptInProgress() {
        String order = newReceipt(product, 5);
        var receipt = receipt(order, "LOT-" + order, null);
        assertThat(inbound.isPosted(receipt)).isFalse();

        HeldTransaction posting = holdTransaction(() -> receive(order));
        AtomicBoolean posted = new AtomicBoolean();
        Future<Void> check = async(() -> posted.set(inbound.isPosted(receipt)));

        assertBlocked(check);
        assertThat(posting.commit()).isNull();
        assertThat(outcome(check)).isNull();
        assertThat(posted).isTrue();
    }

    private String newReceipt(String productId, int quantity) {
        return newReceipt(List.of(new LotReceipt(productId, "LOT", null, quantity)));
    }

    private String newReceipt(List<LotReceipt> lines) {
        String id = UUID.randomUUID().toString();
        orders.put(id, lines);
        return id;
    }

    private void receive(String id) {
        receive(id, "LOT-" + id, null);
    }

    private void receive(String id, String lot, LocalDate expiry) {
        inbound.receive(receipt(id, lot, expiry));
    }

    private InboundReceipt receipt(String id, String lot, LocalDate expiry) {
        List<LotReceipt> lines = orders.get(id).stream()
                .map(line -> new LotReceipt(line.productId(), lot, expiry, line.quantity())).toList();
        return new InboundReceipt(id, warehouse.getId(), SEED_USER_ID, SEED_USERNAME, lines);
    }
}

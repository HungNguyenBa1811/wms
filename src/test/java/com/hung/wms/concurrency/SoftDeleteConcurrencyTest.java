package com.hung.wms.concurrency;

import com.hung.wms.common.exception.ResourceInUseException;
import com.hung.wms.common.exception.ResourceNotFoundException;
import com.hung.wms.product.entity.ProductEntity;
import com.hung.wms.purchaseorder.enums.PurchaseOrderStatus;
import com.hung.wms.supplier.entity.SupplierEntity;
import com.hung.wms.warehouse.entity.WarehouseEntity;
import java.util.concurrent.Future;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Xóa mềm song song với tạo PO / add item")
class SoftDeleteConcurrencyTest extends ConcurrencyTestSupport {
    private WarehouseEntity warehouse;
    private ProductEntity product;
    private SupplierEntity supplier;

    @BeforeEach
    void setUp() {
        warehouse = newWarehouse();
        product = newProduct();
        supplier = newSupplier();
    }

    // ---------- Product: đã fix bằng findByIdAndIsDeletedFalseForUpdate ----------

    @Test
    @DisplayName("Add item đang chạy thì xóa product: xóa chờ lock rồi bị 409, product không bị xóa")
    void addItemThenDeleteProduct_deleteWaits_thenInUse() {
        String po = newEmptyPurchaseOrder(supplier.getId(), warehouse.getId());

        HeldTransaction adding = holdTransaction(() -> addItem(po, product.getId(), 3));
        Future<Void> deleting = async(() -> productService.deleteProductById(product.getId()));

        assertBlocked(deleting);
        assertThat(adding.commit()).isNull();
        assertThat(outcome(deleting)).isInstanceOf(ResourceInUseException.class);

        assertThat(isProductDeleted()).isFalse();
        assertThat(itemCount(po)).isEqualTo(1);
    }

    @Test
    @DisplayName("Xóa product đang chạy thì add item: add item chờ lock rồi bị 404, PO không có item")
    void deleteProductThenAddItem_addItemWaits_thenNotFound() {
        String po = newEmptyPurchaseOrder(supplier.getId(), warehouse.getId());

        HeldTransaction deleting = holdTransaction(() -> productService.deleteProductById(product.getId()));
        Future<Void> adding = async(() -> addItem(po, product.getId(), 3));

        assertBlocked(adding);
        assertThat(deleting.commit()).isNull();
        assertThat(outcome(adding)).isInstanceOf(ResourceNotFoundException.class);

        assertThat(isProductDeleted()).isTrue();
        assertThat(itemCount(po)).isZero();
    }

    @Test
    @DisplayName("Tạo PO có product đang chạy thì xóa product: xóa chờ lock rồi bị 409")
    void createPurchaseOrderThenDeleteProduct_deleteWaits_thenInUse() {
        HeldTransaction creating = holdTransaction(() ->
                newPurchaseOrder(supplier.getId(), warehouse.getId(), product.getId(), 3));
        Future<Void> deleting = async(() -> productService.deleteProductById(product.getId()));

        assertBlocked(deleting);
        assertThat(creating.commit()).isNull();
        assertThat(outcome(deleting)).isInstanceOf(ResourceInUseException.class);
        assertThat(isProductDeleted()).isFalse();
    }

    @Test
    @DisplayName("Xóa product đang chạy thì tạo PO có product đó: tạo PO chờ lock rồi bị 404")
    void deleteProductThenCreatePurchaseOrder_createWaits_thenNotFound() {
        HeldTransaction deleting = holdTransaction(() -> productService.deleteProductById(product.getId()));
        Future<String> creating = async(() ->
                newPurchaseOrder(supplier.getId(), warehouse.getId(), product.getId(), 3));

        assertBlocked(creating);
        assertThat(deleting.commit()).isNull();
        assertThat(outcome(creating)).isInstanceOf(ResourceNotFoundException.class);
        assertThat(purchaseOrderRepository.existsByPurchaseOrderItems_Product_IdAndStatus(
                product.getId(), PurchaseOrderStatus.PENDING)).isFalse();
    }

    // ---------- Warehouse / Supplier: xóa FOR UPDATE, tạo PO FOR SHARE ----------

    @Test
    @DisplayName("Xóa warehouse đang chạy thì tạo PO vào warehouse đó: tạo PO chờ lock rồi bị 404")
    void deleteWarehouseThenCreatePurchaseOrder_createWaits_thenNotFound() {
        HeldTransaction deleting = holdTransaction(() -> warehouseService.deleteWarehouseById(warehouse.getId()));
        Future<String> creating = async(() -> newEmptyPurchaseOrder(supplier.getId(), warehouse.getId()));

        assertBlocked(creating);
        assertThat(deleting.commit()).isNull();
        assertThat(outcome(creating)).isInstanceOf(ResourceNotFoundException.class);

        assertThat(isWarehouseDeleted()).isTrue();
        assertThat(purchaseOrderRepository.existsByWarehouse_IdAndStatus(warehouse.getId(), PurchaseOrderStatus.PENDING)).isFalse();
    }

    @Test
    @DisplayName("Tạo PO vào warehouse đang chạy thì xóa warehouse: xóa chờ lock rồi bị 409")
    void createPurchaseOrderThenDeleteWarehouse_deleteWaits_thenInUse() {
        HeldTransaction creating = holdTransaction(() -> newEmptyPurchaseOrder(supplier.getId(), warehouse.getId()));
        Future<Void> deleting = async(() -> warehouseService.deleteWarehouseById(warehouse.getId()));

        assertBlocked(deleting);
        assertThat(creating.commit()).isNull();
        assertThat(outcome(deleting)).isInstanceOf(ResourceInUseException.class);
        assertThat(isWarehouseDeleted()).isFalse();
    }

    @Test
    @DisplayName("Xóa supplier đang chạy thì tạo PO của supplier đó: tạo PO chờ lock rồi bị 404")
    void deleteSupplierThenCreatePurchaseOrder_createWaits_thenNotFound() {
        HeldTransaction deleting = holdTransaction(() -> supplierService.deleteSupplierById(supplier.getId()));
        Future<String> creating = async(() -> newEmptyPurchaseOrder(supplier.getId(), warehouse.getId()));

        assertBlocked(creating);
        assertThat(deleting.commit()).isNull();
        assertThat(outcome(creating)).isInstanceOf(ResourceNotFoundException.class);

        assertThat(isSupplierDeleted()).isTrue();
        assertThat(purchaseOrderRepository.existsBySupplier_IdAndStatus(supplier.getId(), PurchaseOrderStatus.PENDING)).isFalse();
    }

    @Test
    @DisplayName("Tạo PO của supplier đang chạy thì xóa supplier: xóa chờ lock rồi bị 409")
    void createPurchaseOrderThenDeleteSupplier_deleteWaits_thenInUse() {
        HeldTransaction creating = holdTransaction(() -> newEmptyPurchaseOrder(supplier.getId(), warehouse.getId()));
        Future<Void> deleting = async(() -> supplierService.deleteSupplierById(supplier.getId()));

        assertBlocked(deleting);
        assertThat(creating.commit()).isNull();
        assertThat(outcome(deleting)).isInstanceOf(ResourceInUseException.class);
        assertThat(isSupplierDeleted()).isFalse();
    }

    @Test
    @DisplayName("2 PO cùng warehouse / supplier tạo song song: FOR SHARE không chặn nhau")
    void twoPurchaseOrdersOnSameWarehouse_doNotBlockEachOther() {
        HeldTransaction first = holdTransaction(() -> newEmptyPurchaseOrder(supplier.getId(), warehouse.getId()));
        Future<String> second = async(() -> newEmptyPurchaseOrder(supplier.getId(), warehouse.getId()));

        assertThat(outcome(second)).isNull();
        assertThat(first.commit()).isNull();
    }

    private boolean isWarehouseDeleted() {
        return warehouseRepository.findById(warehouse.getId()).orElseThrow().getIsDeleted();
    }

    private boolean isSupplierDeleted() {
        return supplierRepository.findById(supplier.getId()).orElseThrow().getIsDeleted();
    }

    private boolean isProductDeleted() {
        return productRepository.findById(product.getId()).orElseThrow().getIsDeleted();
    }
}

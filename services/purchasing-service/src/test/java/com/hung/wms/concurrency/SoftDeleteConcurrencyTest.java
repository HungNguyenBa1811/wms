package com.hung.wms.concurrency;

import com.hung.wms.common.exception.ResourceInUseException;
import com.hung.wms.common.exception.ResourceNotFoundException;
import com.hung.wms.purchaseorder.controller.InternalPurchaseOrderController;
import com.hung.wms.purchaseorder.enums.ProductUsage;
import org.springframework.beans.factory.annotation.Autowired;
import java.util.Set;
import static org.mockito.Mockito.when;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import com.hung.wms.purchaseorder.enums.PurchaseOrderStatus;
import com.hung.wms.supplier.entity.SupplierEntity;
import java.util.concurrent.Future;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Xóa mềm song song với tạo PO / add item")
class SoftDeleteConcurrencyTest extends ConcurrencyTestSupport {
    private String warehouse;
    @Autowired
    private InternalPurchaseOrderController usage;
    private String product;
    private SupplierEntity supplier;

    @BeforeEach
    void setUp() {
        warehouse = newWarehouse();
        product = newProduct();
        supplier = newSupplier();
    }

    @Test
    void addThenDeleteReportsUsageBeforeAndAfterCommit() {
        String po = newEmptyPurchaseOrder(supplier.getId(), warehouse);
        HeldTransaction adding = holdTransaction(() -> addItem(po, product, 3));
        assertThat(usage.usage(product)).isEqualTo(ProductUsage.ORDER_IN_PROGRESS);
        assertThat(adding.commit()).isNull();
        assertThat(usage.usage(product)).isEqualTo(ProductUsage.PENDING_ORDER);
    }

    @Test
    void createThenDeleteReportsUsageBeforeAndAfterCommit() {
        HeldTransaction creating = holdTransaction(() ->
                newPurchaseOrder(supplier.getId(), warehouse, List.of(itemRequest(product, 3))));
        assertThat(usage.usage(product)).isEqualTo(ProductUsage.ORDER_IN_PROGRESS);
        assertThat(creating.commit()).isNull();
        assertThat(usage.usage(product)).isEqualTo(ProductUsage.PENDING_ORDER);
    }

    @Test
    void deleteThenAddRollsBackItemAndReleasesReference() {
        String po = newEmptyPurchaseOrder(supplier.getId(), warehouse);
        when(catalog.activeIds(Set.of(product))).thenReturn(Set.of());
        assertThatThrownBy(() -> addItem(po, product, 3)).isInstanceOf(ResourceNotFoundException.class);
        assertThat(usage.usage(product)).isEqualTo(ProductUsage.UNUSED);
        assertThat(purchaseOrderService.findPurchaseOrderById(po).getItems()).isEmpty();
    }

    @Test
    void deleteThenCreateRollsBackOrderAndReleasesReference() {
        when(catalog.activeIds(Set.of(product))).thenReturn(Set.of());
        assertThatThrownBy(() -> newPurchaseOrder(supplier.getId(), warehouse, List.of(itemRequest(product, 3))))
                .isInstanceOf(ResourceNotFoundException.class);
        assertThat(usage.usage(product)).isEqualTo(ProductUsage.UNUSED);
    }

    @Test
    void deleteThenCreateCannotUseRemovedWarehouse() {
        when(inventory.activeWarehouse(warehouse)).thenReturn(false);
        assertThatThrownBy(() -> newEmptyPurchaseOrder(supplier.getId(), warehouse))
                .isInstanceOf(ResourceNotFoundException.class);
        assertThat(usage.warehouseInUse(warehouse)).isFalse();
    }

    @Test
    void warehouseReportedInUseBeforeAndAfterOrderCommit() {
        HeldTransaction creating = holdTransaction(() -> newEmptyPurchaseOrder(supplier.getId(), warehouse));
        assertThat(usage.warehouseInUse(warehouse)).isTrue();
        assertThat(creating.commit()).isNull();
        assertThat(usage.warehouseInUse(warehouse)).isTrue();
    }

    @Test
    @DisplayName("Xóa supplier đang chạy thì tạo PO của supplier đó: tạo PO chờ lock rồi bị 404")
    void deleteSupplierThenCreatePurchaseOrder_createWaits_thenNotFound() {
        HeldTransaction deleting = holdTransaction(() -> supplierService.deleteSupplierById(supplier.getId()));
        Future<String> creating = async(() -> newEmptyPurchaseOrder(supplier.getId(), warehouse));

        assertBlocked(creating);
        assertThat(deleting.commit()).isNull();
        assertThat(outcome(creating)).isInstanceOf(ResourceNotFoundException.class);

        assertThat(isSupplierDeleted()).isTrue();
        assertThat(purchaseOrderRepository.existsBySupplier_IdAndStatusNot(supplier.getId(), PurchaseOrderStatus.RECEIVED)).isFalse();
    }

    @Test
    @DisplayName("Tạo PO của supplier đang chạy thì xóa supplier: xóa chờ lock rồi bị 409")
    void createPurchaseOrderThenDeleteSupplier_deleteWaits_thenInUse() {
        HeldTransaction creating = holdTransaction(() -> newEmptyPurchaseOrder(supplier.getId(), warehouse));
        Future<Void> deleting = async(() -> supplierService.deleteSupplierById(supplier.getId()));

        assertBlocked(deleting);
        assertThat(creating.commit()).isNull();
        assertThat(outcome(deleting)).isInstanceOf(ResourceInUseException.class);
        assertThat(isSupplierDeleted()).isFalse();
    }

    @Test
    @DisplayName("2 PO cùng warehouse / supplier tạo song song: FOR SHARE không chặn nhau")
    void twoPurchaseOrdersOnSameWarehouse_doNotBlockEachOther() {
        HeldTransaction first = holdTransaction(() -> newEmptyPurchaseOrder(supplier.getId(), warehouse));
        Future<String> second = async(() -> newEmptyPurchaseOrder(supplier.getId(), warehouse));

        assertThat(outcome(second)).isNull();
        assertThat(first.commit()).isNull();
    }

    private boolean isSupplierDeleted() {
        return supplierRepository.findById(supplier.getId()).orElseThrow().getIsDeleted();
    }
}

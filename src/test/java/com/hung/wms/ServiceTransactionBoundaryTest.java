package com.hung.wms;

import com.hung.wms.inventory.service.InventoryService;
import com.hung.wms.inventory.service.LotReceipt;
import com.hung.wms.product.service.ProductLookupService;
import com.hung.wms.stockmovement.service.StockMovementService;
import com.hung.wms.supplier.service.SupplierLookupService;
import com.hung.wms.warehouse.service.WarehouseLookupService;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.IllegalTransactionStateException;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
class ServiceTransactionBoundaryTest {
    @Autowired
    private InventoryService inventoryService;
    @Autowired
    private StockMovementService stockMovementService;
    @Autowired
    private ProductLookupService productLookupService;
    @Autowired
    private SupplierLookupService supplierLookupService;
    @Autowired
    private WarehouseLookupService warehouseLookupService;

    @Test
    void inventoryUpdateRequiresTheCallingBusinessTransaction() {
        assertThatThrownBy(() -> inventoryService.receive("warehouse-1", List.of(new LotReceipt("product-1", "LOT-1", null, 5))))
                .isInstanceOf(IllegalTransactionStateException.class);
    }

    @Test
    void stockMovementRequiresTheCallingBusinessTransaction() {
        assertThatThrownBy(() -> stockMovementService.recordInboundMovement(null, null, null, null, 5, "receive"))
                .isInstanceOf(IllegalTransactionStateException.class);
    }

    @Test
    void productLockCannotBeAcquiredOutsideTheCallingTransaction() {
        assertThatThrownBy(() -> productLookupService.findActiveByIdForUpdate("product-1"))
                .isInstanceOf(IllegalTransactionStateException.class);
    }

    @Test
    void supplierShareLockCannotBeAcquiredOutsideTheCallingTransaction() {
        assertThatThrownBy(() -> supplierLookupService.findActiveByIdForShare("supplier-1"))
                .isInstanceOf(IllegalTransactionStateException.class);
    }

    @Test
    void warehouseShareLockCannotBeAcquiredOutsideTheCallingTransaction() {
        assertThatThrownBy(() -> warehouseLookupService.findActiveByIdForShare("warehouse-1"))
                .isInstanceOf(IllegalTransactionStateException.class);
    }
}

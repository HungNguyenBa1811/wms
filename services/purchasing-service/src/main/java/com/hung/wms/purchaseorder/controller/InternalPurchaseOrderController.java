package com.hung.wms.purchaseorder.controller;

import com.hung.wms.purchaseorder.enums.ProductUsage;
import com.hung.wms.purchaseorder.service.OrderReferenceService;
import com.hung.wms.purchaseorder.service.PurchaseOrderUsageService;
import io.swagger.v3.oas.annotations.Hidden;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@Hidden
@RestController
@RequiredArgsConstructor
public class InternalPurchaseOrderController {
    private final OrderReferenceService references;
    private final PurchaseOrderUsageService orders;

    @GetMapping("/internal/warehouses/{id}/in-use")
    public boolean warehouseInUse(@PathVariable String id) {
        return references.inProgress(OrderReferenceService.warehouse(id)) || orders.hasPendingOrdersForWarehouse(id);
    }

    @GetMapping("/internal/products/{id}/usage")
    public ProductUsage usage(@PathVariable String id) {
        if (references.inProgress(OrderReferenceService.product(id))) return ProductUsage.ORDER_IN_PROGRESS;
        if (orders.hasPendingOrdersForProduct(id)) return ProductUsage.PENDING_ORDER;
        return ProductUsage.UNUSED;
    }
}

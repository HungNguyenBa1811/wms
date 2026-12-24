package com.hung.wms.purchaseorder.controller;

import com.hung.wms.purchaseorder.service.OrderReferences;
import com.hung.wms.purchaseorder.service.PurchaseOrderUsageService;
import io.swagger.v3.oas.annotations.Hidden;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@Hidden
@RestController
@RequiredArgsConstructor
public class ProductUsageController {
    public enum Usage { UNUSED, PENDING_ORDER, ORDER_IN_PROGRESS }

    private final OrderReferences references;
    private final PurchaseOrderUsageService orders;

    @GetMapping("/internal/warehouses/{id}/in-use")
    public boolean warehouseInUse(@PathVariable String id) {
        return references.inProgress(OrderReferences.warehouse(id)) || orders.hasPendingOrdersForWarehouse(id);
    }

    @GetMapping("/internal/products/{id}/usage")
    public Usage usage(@PathVariable String id) {
        if (references.inProgress(OrderReferences.product(id))) return Usage.ORDER_IN_PROGRESS;
        if (orders.hasPendingOrdersForProduct(id)) return Usage.PENDING_ORDER;
        return Usage.UNUSED;
    }
}

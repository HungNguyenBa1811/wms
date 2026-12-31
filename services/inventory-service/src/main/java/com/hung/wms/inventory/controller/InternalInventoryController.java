package com.hung.wms.inventory.controller;

import com.hung.wms.common.exception.ResourceNotFoundException;
import com.hung.wms.inventory.dto.internal.InboundReceipt;
import com.hung.wms.inventory.service.InboundReceiptService;
import com.hung.wms.inventory.service.InventoryService;
import com.hung.wms.warehouse.service.WarehouseLookupService;
import io.swagger.v3.oas.annotations.Hidden;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@Hidden
@RestController
@RequiredArgsConstructor
public class InternalInventoryController {
    private final InventoryService inventory;
    private final InboundReceiptService receipts;
    private final WarehouseLookupService warehouses;

    @GetMapping("/internal/products/{id}/in-stock")
    public boolean inStock(@PathVariable String id) {
        return inventory.hasStockForProduct(id);
    }

    @GetMapping("/internal/warehouses/{id}/active")
    @Transactional
    public boolean active(@PathVariable String id) {
        return warehouses.findActiveByIdForShare(id).filter(w -> w.getId().equals(id)).isPresent();
    }

    @GetMapping("/internal/receipts/{orderId}")
    public InboundReceipt receipt(@PathVariable String orderId) {
        return receipts.findByOrderId(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("receipt.notFound", orderId));
    }
}

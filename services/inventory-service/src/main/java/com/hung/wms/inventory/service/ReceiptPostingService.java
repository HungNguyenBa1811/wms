package com.hung.wms.inventory.service;

import com.hung.wms.common.exception.ResourceNotFoundException;
import com.hung.wms.stockmovement.service.StockMovementService;
import com.hung.wms.warehouse.service.WarehouseLookupService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
class ReceiptPostingService {
    private final WarehouseLookupService warehouses;
    private final InventoryService inventory;
    private final StockMovementService movements;

    @Transactional(propagation = Propagation.MANDATORY)
    public void post(InboundReceipt receipt) {
        var warehouse = warehouses.findActiveByIdForShare(receipt.warehouseId())
                .orElseThrow(() -> new ResourceNotFoundException("Warehouse not found with id: " + receipt.warehouseId()));
        var lots = inventory.receive(warehouse.getId(), receipt.items());
        movements.recordInboundMovements(receipt, lots);
    }
}

package com.hung.wms.inventory.service;

import com.hung.wms.common.exception.BadRequestException;
import com.hung.wms.common.exception.InvalidStateException;
import com.hung.wms.common.exception.ResourceNotFoundException;
import com.hung.wms.inventory.repository.InventoryReceiptRepository;
import com.hung.wms.stockmovement.service.StockMovementService;
import com.hung.wms.warehouse.service.WarehouseLookupService;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

@Service
@RequiredArgsConstructor
public class InboundReceiptService {
    private final InventoryReceiptRepository receipts;
    private final WarehouseLookupService warehouses;
    private final InventoryService inventory;
    private final StockMovementService movements;
    private final JsonMapper json;

    @Transactional
    public void receive(InboundReceipt receipt) {
        if (receipt.items().stream().map(LotReceipt::productId).distinct().count() != receipt.items().size())
            throw new BadRequestException("Duplicate product in receipt");

        String payload = json.writeValueAsString(receipt);
        String claim = UUID.randomUUID().toString();
        receipts.claim(receipt.orderId(), claim, payload);
        var saved = receipts.findByIdForUpdate(receipt.orderId()).orElseThrow();
        if (!saved.getPayload().equals(payload))
            throw new InvalidStateException("Receipt already applied with different data");
        if (!saved.getClaimId().equals(claim)) return;

        var warehouse = warehouses.findActiveByIdForShare(receipt.warehouseId())
                .orElseThrow(() -> new ResourceNotFoundException("Warehouse not found with id: " + receipt.warehouseId()));
        var lots = inventory.receive(warehouse.getId(), receipt.items());
        for (LotReceipt line : receipt.items()) {
            movements.recordInboundMovement(line.productId(), warehouse, lots.get(line.productId()), receipt.userId(),
                    line.quantity(), "Receive purchase order " + receipt.orderId());
        }
    }
}

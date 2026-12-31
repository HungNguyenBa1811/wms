package com.hung.wms.stockmovement.mapper;

import com.hung.wms.inventory.dto.internal.InboundReceipt;
import com.hung.wms.inventory.entity.InventoryLotEntity;
import com.hung.wms.stockmovement.dto.response.StockMovementResponse;
import com.hung.wms.stockmovement.entity.StockMovementEntity;
import com.hung.wms.stockmovement.enums.MovementType;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
public class StockMovementMapper {
    @Autowired
    private ModelMapper modelMapper;

    public StockMovementEntity toInboundMovement(InboundReceipt receipt, InventoryLotEntity lot, int quantity) {
        StockMovementEntity movement = new StockMovementEntity();
        movement.setProductId(lot.getProductId());
        movement.setWarehouse(lot.getWarehouse());
        movement.setLot(lot);
        movement.setPerformedBy(receipt.userId());
        movement.setMovementType(MovementType.IN);
        movement.setQuantity(quantity);
        movement.setReason("Receive purchase order " + receipt.orderId());
        return movement;
    }

    public StockMovementResponse toResponse(StockMovementEntity stockMovement) {
        return modelMapper.map(stockMovement, StockMovementResponse.class);
    }
}

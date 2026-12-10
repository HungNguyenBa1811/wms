package com.hung.wms.stockmovement.mapper;

import com.hung.wms.inventory.entity.InventoryLotEntity;
import com.hung.wms.product.entity.ProductEntity;
import com.hung.wms.stockmovement.dto.response.StockMovementResponse;
import com.hung.wms.stockmovement.entity.StockMovementEntity;
import com.hung.wms.stockmovement.enums.MovementType;
import com.hung.wms.user.entity.UserEntity;
import com.hung.wms.warehouse.entity.WarehouseEntity;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
public class StockMovementMapper {
    @Autowired
    private ModelMapper modelMapper;

    public StockMovementEntity toEntity(ProductEntity product, WarehouseEntity warehouse, InventoryLotEntity lot,
                                        UserEntity performedBy, MovementType movementType, Integer quantity,
                                        String reason) {
        StockMovementEntity stockMovement = new StockMovementEntity();
        stockMovement.setProduct(product);
        stockMovement.setWarehouse(warehouse);
        stockMovement.setLot(lot);
        stockMovement.setPerformedBy(performedBy);
        stockMovement.setMovementType(movementType);
        stockMovement.setQuantity(quantity);
        stockMovement.setReason(reason);
        return stockMovement;
    }

    public StockMovementResponse toResponse(StockMovementEntity stockMovement) {
        return modelMapper.map(stockMovement, StockMovementResponse.class);
    }
}

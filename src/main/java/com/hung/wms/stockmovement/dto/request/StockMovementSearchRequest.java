package com.hung.wms.stockmovement.dto.request;

import com.hung.wms.stockmovement.enums.MovementType;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class StockMovementSearchRequest {
    private String warehouseId, productId;
    private MovementType movementType;
}

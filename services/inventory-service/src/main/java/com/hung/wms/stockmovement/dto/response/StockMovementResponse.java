package com.hung.wms.stockmovement.dto.response;

import java.time.LocalDate;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class StockMovementResponse {
    private String id, productId, warehouseId, performedBy, movementType, reason;
    private String lotId, lotNumber;
    private LocalDate expiryDate;
    private Integer quantity;
    private LocalDateTime createdAt;
    private String createdBy;
}

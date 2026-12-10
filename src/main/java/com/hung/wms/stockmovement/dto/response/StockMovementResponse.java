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
    // Expiry date of the lot, null = does not expire
    private LocalDate expiryDate;
    private Integer quantity;
    private LocalDateTime createdAt;
    // Username of the logged-in user who created the row (JPA auditing), null if created without login
    private String createdBy;
}

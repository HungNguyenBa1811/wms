package com.hung.wms.inventory.dto.response;

import java.time.LocalDate;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class InventoryLotResponse {
    private String id, warehouseId, productId, lotNumber;
    // null = the goods of this lot do not expire
    private LocalDate expiryDate;
    private Integer quantity;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private String createdBy;
}

package com.hung.wms.inventory.dto.response;

import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class InventoryResponse {
    private String id, warehouseId, productId;
    private Long quantity;
    private LocalDateTime updatedAt;
    private LocalDateTime createdAt;
    private String createdBy;
}

package com.hung.wms.inventory.dto.request;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class InventorySearchRequest {
    private String warehouseId, productId;
}

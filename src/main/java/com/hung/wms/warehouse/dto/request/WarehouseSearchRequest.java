package com.hung.wms.warehouse.dto.request;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class WarehouseSearchRequest {
    private String warehouseCode, name, location;
}

package com.hung.wms.warehouse.dto.response;

import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class WarehouseResponse {
    private String id, warehouseCode, name, location;
    private LocalDateTime createdAt;
    private String createdBy;
}

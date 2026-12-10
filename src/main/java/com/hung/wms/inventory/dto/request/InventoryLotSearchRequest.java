package com.hung.wms.inventory.dto.request;

import java.time.LocalDate;
import lombok.Getter;
import lombok.Setter;
import org.springframework.format.annotation.DateTimeFormat;

@Getter
@Setter
public class InventoryLotSearchRequest {
    private String warehouseId, productId, lotNumber;

    // Lots expiring strictly before this date (yyyy-MM-dd), e.g. goods about to expire. Lots without expiry never match
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate expiryBefore;
}

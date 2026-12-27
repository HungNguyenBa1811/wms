package com.hung.wms.purchaseorder.dto.request;

import com.hung.wms.purchaseorder.enums.PurchaseOrderStatus;
import java.time.LocalDate;
import lombok.Getter;
import lombok.Setter;
import org.springframework.format.annotation.DateTimeFormat;

@Getter
@Setter
public class PurchaseOrderSearchRequest {
    private PurchaseOrderStatus status;
    private String supplierId, warehouseId;
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate from, to;
}

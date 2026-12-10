package com.hung.wms.purchaseorder.dto.request;

import com.hung.wms.purchaseorder.enums.PurchaseOrderStatus;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class PurchaseOrderSearchRequest {
    private PurchaseOrderStatus status;
    private String supplierId, warehouseId;
}

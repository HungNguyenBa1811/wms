package com.hung.wms.purchaseorder.dto.response;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class PurchaseOrderResponse {
    private String id, supplierId, warehouseId, status;
    private LocalDateTime createdAt;
    private String createdBy;
    private int retryCount;
    private LocalDateTime nextRetryAt;
    private String lastError;
    private LocalDateTime receivedAt;
    private ReceivedByResponse receivedBy;
    private List<PurchaseOrderItemResponse> items = new ArrayList<>();
}

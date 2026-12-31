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
    // RECEIVING without an answer for too long: the receiver can send it again, an admin can reconcile
    private boolean receiptOverdue;
    private String lastError;
    private LocalDateTime receivedAt;
    private ReceivedByResponse receivedBy;
    private List<PurchaseOrderItemResponse> items = new ArrayList<>();
}

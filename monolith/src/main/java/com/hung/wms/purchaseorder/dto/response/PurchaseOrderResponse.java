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
    // Username of the logged-in user who created the row (JPA auditing), null if created without login
    private String createdBy;
    private LocalDateTime receivedAt;
    // null while PENDING
    private ReceivedByResponse receivedBy;
    private List<PurchaseOrderItemResponse> items = new ArrayList<>();
}

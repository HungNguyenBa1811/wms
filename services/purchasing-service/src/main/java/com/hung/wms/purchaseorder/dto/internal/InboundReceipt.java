package com.hung.wms.purchaseorder.dto.internal;

import java.time.LocalDate;
import java.util.List;
import lombok.Builder;

@Builder
public record InboundReceipt(String orderId, String warehouseId, String userId, String username,
                             List<LotReceipt> items) {
    @Builder
    public record LotReceipt(String productId, String lotNumber, LocalDate expiryDate, int quantity) {}
}

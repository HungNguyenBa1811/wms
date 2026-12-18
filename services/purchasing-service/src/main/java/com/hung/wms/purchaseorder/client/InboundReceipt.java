package com.hung.wms.purchaseorder.client;

import java.time.LocalDate;
import java.util.List;

public record InboundReceipt(String orderId, String warehouseId, String userId, List<LotReceipt> items) {
    public record LotReceipt(String productId, String lotNumber, LocalDate expiryDate, int quantity) {}
}

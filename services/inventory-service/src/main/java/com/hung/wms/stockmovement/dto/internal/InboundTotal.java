package com.hung.wms.stockmovement.dto.internal;

public record InboundTotal(String warehouseId, String productId, Long totalQuantity, Long movementCount) {}

package com.hung.wms.stockmovement.service;

public record InboundTotal(String warehouseId, String productId, Long totalQuantity, Long movementCount) {}

package com.hung.wms.inventory.dto.response;

public record StockSummaryResponse(String warehouseId, Long totalQuantity, Long productCount, Long lotCount) {}

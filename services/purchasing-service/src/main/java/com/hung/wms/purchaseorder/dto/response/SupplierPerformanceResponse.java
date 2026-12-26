package com.hung.wms.purchaseorder.dto.response;

import java.math.BigDecimal;

public record SupplierPerformanceResponse(String supplierId, String supplierName, Long orderCount, Long receivedCount,
                                          BigDecimal orderValue, Double averageLeadTimeHours) {}

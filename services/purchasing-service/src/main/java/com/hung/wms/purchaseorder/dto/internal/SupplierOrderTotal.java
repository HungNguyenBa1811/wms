package com.hung.wms.purchaseorder.dto.internal;

public record SupplierOrderTotal(String supplierId, String supplierName, Long orderCount, Long receivedCount,
                                 Double averageLeadTimeSeconds) {}

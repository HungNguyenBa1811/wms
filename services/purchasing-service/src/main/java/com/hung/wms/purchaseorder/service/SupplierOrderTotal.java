package com.hung.wms.purchaseorder.service;

public record SupplierOrderTotal(String supplierId, String supplierName, Long orderCount, Long receivedCount,
                                 Double averageLeadTimeSeconds) {}

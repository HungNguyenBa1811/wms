package com.hung.wms.purchaseorder.service;

public interface PurchaseOrderUsageService {
    boolean hasPendingOrdersForProduct(String id);
    boolean hasPendingOrdersForWarehouse(String id);
    boolean hasPendingOrdersForSupplier(String id);
}

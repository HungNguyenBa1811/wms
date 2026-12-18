package com.hung.wms.purchaseorder.service.impl;

import com.hung.wms.purchaseorder.enums.PurchaseOrderStatus;
import com.hung.wms.purchaseorder.repository.PurchaseOrderRepository;
import com.hung.wms.purchaseorder.service.PurchaseOrderUsageService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PurchaseOrderUsageServiceImpl implements PurchaseOrderUsageService {
    @Autowired
    private PurchaseOrderRepository purchaseOrderRepository;

    @Override
    @Transactional(readOnly = true)
    public boolean hasPendingOrdersForProduct(String id) {
        return purchaseOrderRepository.existsByPurchaseOrderItems_ProductIdAndStatusNot(id, PurchaseOrderStatus.RECEIVED);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean hasPendingOrdersForWarehouse(String id) {
        return purchaseOrderRepository.existsByWarehouseIdAndStatusNot(id, PurchaseOrderStatus.RECEIVED);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean hasPendingOrdersForSupplier(String id) {
        return purchaseOrderRepository.existsBySupplier_IdAndStatusNot(id, PurchaseOrderStatus.RECEIVED);
    }
}

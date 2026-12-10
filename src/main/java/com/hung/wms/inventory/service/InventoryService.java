package com.hung.wms.inventory.service;

import com.hung.wms.common.dto.response.PageResponse;
import com.hung.wms.inventory.dto.request.InventorySearchRequest;
import com.hung.wms.inventory.dto.response.InventoryResponse;
import java.util.Map;
import org.springframework.data.domain.Pageable;

public interface InventoryService {
    PageResponse<InventoryResponse> findAllInventories(InventorySearchRequest request, Pageable pageable);

    boolean hasStockForProduct(String productId);
    boolean hasStockForWarehouse(String warehouseId);
    void addQuantities(String warehouseId, Map<String, Integer> quantities);

}

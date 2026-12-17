package com.hung.wms.inventory.service;

import com.hung.wms.common.dto.response.PageResponse;
import com.hung.wms.inventory.dto.request.InventoryLotSearchRequest;
import com.hung.wms.inventory.dto.request.InventorySearchRequest;
import com.hung.wms.inventory.dto.response.InventoryLotResponse;
import com.hung.wms.inventory.dto.response.InventoryResponse;
import com.hung.wms.inventory.entity.InventoryLotEntity;
import java.util.List;
import java.util.Map;
import org.springframework.data.domain.Pageable;

public interface InventoryService {
    PageResponse<InventoryResponse> findAllInventories(InventorySearchRequest request, Pageable pageable);
    PageResponse<InventoryLotResponse> findAllLots(InventoryLotSearchRequest request, Pageable pageable);

    boolean hasStockForProduct(String productId);
    boolean hasStockForWarehouse(String warehouseId);

    /**
     * Puts received goods into a warehouse: adds to the inventory total of each product and to its lot (creating
     * missing rows). Returns the lot of each received product, keyed by product id.
     */
    Map<String, InventoryLotEntity> receive(String warehouseId, List<LotReceipt> receipts);
}

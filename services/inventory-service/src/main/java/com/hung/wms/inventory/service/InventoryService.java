package com.hung.wms.inventory.service;

import com.hung.wms.common.dto.response.PageResponse;
import com.hung.wms.inventory.dto.internal.ExpiryTotal;
import com.hung.wms.inventory.dto.internal.LotReceipt;
import com.hung.wms.inventory.dto.request.InventoryLotSearchRequest;
import com.hung.wms.inventory.dto.request.InventorySearchRequest;
import com.hung.wms.inventory.dto.response.InventoryLotResponse;
import com.hung.wms.inventory.dto.response.InventoryResponse;
import com.hung.wms.inventory.dto.response.StockSummaryResponse;
import com.hung.wms.inventory.entity.InventoryLotEntity;
import java.util.List;
import java.util.Map;
import org.springframework.data.domain.Pageable;

public interface InventoryService {
    PageResponse<InventoryResponse> findAllInventories(InventorySearchRequest request, Pageable pageable);
    PageResponse<InventoryLotResponse> findAllLots(InventoryLotSearchRequest request, Pageable pageable);
    InventoryLotResponse findLotById(String id);

    List<StockSummaryResponse> summarizeByWarehouse(String productId);
    List<ExpiryTotal> sumByExpiryDate(String warehouseId);

    boolean hasStockForProduct(String productId);
    boolean hasStockForWarehouse(String warehouseId);

    Map<String, InventoryLotEntity> receive(String warehouseId, List<LotReceipt> receipts);
}

package com.hung.wms.stockmovement.service;

import com.hung.wms.common.dto.response.PageResponse;
import com.hung.wms.inventory.entity.InventoryLotEntity;
import com.hung.wms.product.entity.ProductEntity;
import com.hung.wms.stockmovement.dto.request.StockMovementSearchRequest;
import com.hung.wms.stockmovement.dto.response.StockMovementResponse;
import com.hung.wms.user.entity.UserEntity;
import com.hung.wms.warehouse.entity.WarehouseEntity;
import org.springframework.data.domain.Pageable;

public interface StockMovementService {
    PageResponse<StockMovementResponse> findAllStockMovements(StockMovementSearchRequest request, Pageable pageable);
    StockMovementResponse findStockMovementById(String id);

    void recordInboundMovement(ProductEntity product, WarehouseEntity warehouse, InventoryLotEntity lot,
                               UserEntity performedBy, Integer quantity, String reason);

}

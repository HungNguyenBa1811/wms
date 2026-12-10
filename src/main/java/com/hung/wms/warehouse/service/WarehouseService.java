package com.hung.wms.warehouse.service;

import com.hung.wms.common.dto.response.PageResponse;
import com.hung.wms.warehouse.dto.request.WarehouseRequest;
import com.hung.wms.warehouse.dto.request.WarehouseSearchRequest;
import com.hung.wms.warehouse.dto.response.WarehouseResponse;
import org.springframework.data.domain.Pageable;

public interface WarehouseService {
    WarehouseResponse createWarehouse(WarehouseRequest request);
    WarehouseResponse updateWarehouse(String id, WarehouseRequest request);
    PageResponse<WarehouseResponse> findAllWarehouses(WarehouseSearchRequest request, Pageable pageable);
    WarehouseResponse findWarehouseById(String id);
    void deleteWarehouseById(String id);
}

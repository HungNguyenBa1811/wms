package com.hung.wms.inventory.service.impl;

import com.hung.wms.common.dto.response.PageResponse;
import com.hung.wms.inventory.dto.request.InventorySearchRequest;
import com.hung.wms.inventory.dto.response.InventoryResponse;
import com.hung.wms.inventory.entity.InventoryEntity;
import com.hung.wms.inventory.mapper.InventoryMapper;
import com.hung.wms.inventory.repository.InventoryRepository;
import com.hung.wms.inventory.repository.specification.InventorySpecification;
import com.hung.wms.inventory.service.InventoryService;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class InventoryServiceImpl implements InventoryService {
    @Autowired
    private InventoryRepository inventoryRepository;

    @Autowired
    private InventoryMapper inventoryMapper;

    @Override
    @Transactional(readOnly = true)
    public PageResponse<InventoryResponse> findAllInventories(InventorySearchRequest request, Pageable pageable) {
        Page<InventoryEntity> inventoryEntityPage = inventoryRepository
                .findAll(InventorySpecification.search(request), pageable);
        return new PageResponse<>(inventoryEntityPage.map(inventoryMapper::toResponse));
    }

    @Override
    @Transactional(readOnly = true)
    public boolean hasStockForProduct(String productId) {
        return inventoryRepository.existsByProduct_IdAndQuantityGreaterThan(productId, 0);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean hasStockForWarehouse(String warehouseId) {
        return inventoryRepository.existsByWarehouse_IdAndQuantityGreaterThan(warehouseId, 0);
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void addQuantities(String warehouseId, Map<String, Integer> quantities) {
        inventoryRepository.addQuantities(warehouseId, quantities);
    }

}

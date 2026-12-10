package com.hung.wms.warehouse.service.impl;

import com.hung.wms.common.dto.response.PageResponse;
import com.hung.wms.common.exception.ResourceDuplicateException;
import com.hung.wms.common.repository.ConstraintViolations;
import com.hung.wms.common.exception.ResourceInUseException;
import com.hung.wms.common.exception.ResourceNotFoundException;
import com.hung.wms.inventory.service.InventoryService;
import com.hung.wms.purchaseorder.service.PurchaseOrderUsageService;
import com.hung.wms.warehouse.dto.request.WarehouseRequest;
import com.hung.wms.warehouse.dto.request.WarehouseSearchRequest;
import com.hung.wms.warehouse.dto.response.WarehouseResponse;
import com.hung.wms.warehouse.entity.WarehouseEntity;
import com.hung.wms.warehouse.mapper.WarehouseMapper;
import com.hung.wms.warehouse.repository.specification.WarehouseSpecification;
import com.hung.wms.warehouse.repository.WarehouseRepository;
import com.hung.wms.warehouse.service.WarehouseService;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class WarehouseServiceImpl implements WarehouseService {
    @Autowired
    private WarehouseRepository warehouseRepository;

    @Autowired
    private InventoryService inventoryService;

    @Autowired
    private PurchaseOrderUsageService purchaseOrderUsageService;

    @Autowired
    private WarehouseMapper warehouseMapper;

    @Autowired
    private ModelMapper modelMapper;

    @Override
    @Transactional
    public WarehouseResponse createWarehouse(WarehouseRequest warehouse) {
        if (warehouseRepository.existsByWarehouseCode(warehouse.getWarehouseCode()))
            throw new ResourceDuplicateException("Warehouse already exists");
        WarehouseEntity warehouseEntity = warehouseMapper.toEntity(warehouse);
        // existsByWarehouseCode does not see a warehouse another request is creating right now. Flush here so the
        // unique key on warehouse_code fails inside this method (409) instead of at commit (500)
        try {
            return warehouseMapper.toResponse(warehouseRepository.saveAndFlush(warehouseEntity));
        } catch (DataIntegrityViolationException ex) {
            if (ConstraintViolations.isUniqueViolation(ex))
                throw new ResourceDuplicateException("Warehouse already exists");
            throw ex;
        }
    }

    @Override
    @Transactional
    public WarehouseResponse updateWarehouse(String id, WarehouseRequest warehouse) {
        if (warehouseRepository.existsByWarehouseCodeAndIdNot(warehouse.getWarehouseCode(), id)) {
            throw new ResourceDuplicateException("Warehouse code already exists");
        }
        WarehouseEntity warehouseEntity = warehouseRepository
                .findByIdAndIsDeletedFalse(id)
                .orElseThrow(() -> new ResourceNotFoundException("Warehouse not found with id: " + id));
        modelMapper.map(warehouse, warehouseEntity);
        return warehouseMapper.toResponse(warehouseRepository.save(warehouseEntity));
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<WarehouseResponse> findAllWarehouses(WarehouseSearchRequest warehouseSearchRequest, Pageable pageable) {
        Page<WarehouseEntity> warehouseEntityPage = warehouseRepository.findAll(WarehouseSpecification.search(warehouseSearchRequest), pageable);
        return new PageResponse<>(warehouseEntityPage.map(warehouseMapper::toResponse));
    }

    @Override
    @Transactional(readOnly = true)
    public WarehouseResponse findWarehouseById(String id) {
        WarehouseEntity warehouse = warehouseRepository
                .findByIdAndIsDeletedFalse(id)
                .orElseThrow(() -> new ResourceNotFoundException("Warehouse not found with id: " + id));
        return warehouseMapper.toResponse(warehouse);
    }

    @Override
    @Transactional
    public void deleteWarehouseById(String id) {
        // FOR UPDATE: waits for a create PO holding this row (FOR SHARE), so the pending PO check below sees it
        WarehouseEntity warehouse = warehouseRepository
                .findByIdAndIsDeletedFalseForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException("Warehouse not found with id: " + id));
        if (inventoryService.hasStockForWarehouse(id))
            throw new ResourceInUseException("Cannot delete warehouse " + id + ": it still has stock in inventory");
        if (purchaseOrderUsageService.hasPendingOrdersForWarehouse(id))
            throw new ResourceInUseException("Cannot delete warehouse " + id + ": it has a pending purchase order");
        warehouse.setIsDeleted(true);
        warehouseRepository.save(warehouse);
    }
}

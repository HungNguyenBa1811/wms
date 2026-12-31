package com.hung.wms.supplier.service.impl;

import com.hung.wms.common.dto.response.PageResponse;
import com.hung.wms.common.exception.ResourceInUseException;
import com.hung.wms.common.exception.ResourceNotFoundException;
import com.hung.wms.common.service.CreateRequestService;
import com.hung.wms.purchaseorder.service.PurchaseOrderUsageService;
import com.hung.wms.supplier.dto.request.SupplierRequest;
import com.hung.wms.supplier.dto.request.SupplierSearchRequest;
import com.hung.wms.supplier.dto.response.SupplierResponse;
import com.hung.wms.supplier.entity.SupplierEntity;
import com.hung.wms.supplier.mapper.SupplierMapper;
import com.hung.wms.supplier.repository.specification.SupplierSpecification;
import com.hung.wms.supplier.repository.SupplierRepository;
import com.hung.wms.supplier.service.SupplierService;
import java.util.UUID;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SupplierServiceImpl implements SupplierService {
    @Autowired
    private SupplierRepository supplierRepository;

    @Autowired
    private PurchaseOrderUsageService purchaseOrderUsageService;

    @Autowired
    private CreateRequestService createRequestService;

    @Autowired
    private SupplierMapper supplierMapper;

    @Autowired
    private ModelMapper modelMapper;

    @Override
    @Transactional
    public SupplierResponse createSupplier(SupplierRequest request, UUID requestKey) {
        return createRequestService.run(requestKey, request, () -> create(request), SupplierResponse::getId, this::findSupplierById);
    }

    private SupplierResponse create(SupplierRequest request) {
        SupplierEntity supplier = supplierMapper.toEntity(request);
        return supplierMapper.toResponse(supplierRepository.save(supplier));
    }

    @Override
    @Transactional
    public SupplierResponse updateSupplier(String id, SupplierRequest request) {
        SupplierEntity supplier = supplierRepository
                .findByIdAndIsDeletedFalse(id)
                .orElseThrow(() -> new ResourceNotFoundException("supplier.notFound", id));
        modelMapper.map(request, supplier);
        return supplierMapper.toResponse(supplierRepository.save(supplier));
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<SupplierResponse> findAllSuppliers(SupplierSearchRequest supplierSearchRequest, Pageable pageable) {
        Page<SupplierEntity> supplierEntityPage = supplierRepository.findAll(SupplierSpecification.search(supplierSearchRequest), pageable);
        return new PageResponse<>(supplierEntityPage.map(supplierMapper::toResponse));
    }

    @Override
    @Transactional(readOnly = true)
    public SupplierResponse findSupplierById(String id) {
        SupplierEntity supplier = supplierRepository
                .findByIdAndIsDeletedFalse(id)
                .orElseThrow(() -> new ResourceNotFoundException("supplier.notFound", id));
        return supplierMapper.toResponse(supplier);
    }

    @Override
    @Transactional
    public void deleteSupplierById(String id) {
        // Waits for a create PO holding this row, so the check below sees that PO
        SupplierEntity supplier = supplierRepository
                .findByIdAndIsDeletedFalseForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException("supplier.notFound", id));
        if (purchaseOrderUsageService.hasPendingOrdersForSupplier(id))
            throw new ResourceInUseException("supplier.inPendingOrder", id);
        supplier.setIsDeleted(true);
        supplierRepository.save(supplier);
    }
}

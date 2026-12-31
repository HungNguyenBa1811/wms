package com.hung.wms.supplier.service;

import com.hung.wms.common.dto.response.PageResponse;
import com.hung.wms.supplier.dto.request.SupplierRequest;
import com.hung.wms.supplier.dto.request.SupplierSearchRequest;
import com.hung.wms.supplier.dto.response.SupplierResponse;
import java.util.UUID;
import org.springframework.data.domain.Pageable;

public interface SupplierService {
    SupplierResponse createSupplier(SupplierRequest request, UUID requestKey);
    SupplierResponse updateSupplier(String id, SupplierRequest request);
    PageResponse<SupplierResponse> findAllSuppliers(SupplierSearchRequest request, Pageable pageable);
    SupplierResponse findSupplierById(String id);
    void deleteSupplierById(String id);
}

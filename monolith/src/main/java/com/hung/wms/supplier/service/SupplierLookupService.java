package com.hung.wms.supplier.service;

import com.hung.wms.supplier.entity.SupplierEntity;
import java.util.Optional;

public interface SupplierLookupService {
    Optional<SupplierEntity> findActiveByIdForShare(String id);
}

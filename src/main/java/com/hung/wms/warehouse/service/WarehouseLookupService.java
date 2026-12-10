package com.hung.wms.warehouse.service;

import com.hung.wms.warehouse.entity.WarehouseEntity;
import java.util.Optional;

public interface WarehouseLookupService {
    Optional<WarehouseEntity> findActiveByIdForShare(String id);
}

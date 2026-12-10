package com.hung.wms.warehouse.service.impl;

import com.hung.wms.warehouse.entity.WarehouseEntity;
import com.hung.wms.warehouse.repository.WarehouseRepository;
import com.hung.wms.warehouse.service.WarehouseLookupService;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class WarehouseLookupServiceImpl implements WarehouseLookupService {
    @Autowired
    private WarehouseRepository repository;

    @Override
    @Transactional(readOnly = true)
    public Optional<WarehouseEntity> findActiveById(String id) {
        return repository.findByIdAndIsDeletedFalse(id);
    }
}

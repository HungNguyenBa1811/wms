package com.hung.wms.warehouse.service.impl;

import com.hung.wms.warehouse.entity.WarehouseEntity;
import com.hung.wms.warehouse.repository.WarehouseRepository;
import com.hung.wms.warehouse.service.WarehouseLookupService;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class WarehouseLookupServiceImpl implements WarehouseLookupService {
    @Autowired
    private WarehouseRepository repository;

    // MANDATORY: the shared lock only means something inside the caller's transaction (receipt / warehouse check)
    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public Optional<WarehouseEntity> findActiveByIdForShare(String id) {
        return repository.findByIdAndIsDeletedFalseForShare(id);
    }
}

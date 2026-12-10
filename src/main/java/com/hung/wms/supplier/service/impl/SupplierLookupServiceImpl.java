package com.hung.wms.supplier.service.impl;

import com.hung.wms.supplier.entity.SupplierEntity;
import com.hung.wms.supplier.repository.SupplierRepository;
import com.hung.wms.supplier.service.SupplierLookupService;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SupplierLookupServiceImpl implements SupplierLookupService {
    @Autowired
    private SupplierRepository repository;

    // MANDATORY: the shared lock only means something inside the caller's transaction (create PO)
    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public Optional<SupplierEntity> findActiveByIdForShare(String id) {
        return repository.findByIdAndIsDeletedFalseForShare(id);
    }
}

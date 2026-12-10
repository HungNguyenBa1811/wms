package com.hung.wms.product.service.impl;

import com.hung.wms.product.entity.ProductEntity;
import com.hung.wms.product.repository.ProductRepository;
import com.hung.wms.product.service.ProductLookupService;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProductLookupServiceImpl implements ProductLookupService {
    @Autowired
    private ProductRepository repository;

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public Optional<ProductEntity> findActiveByIdForUpdate(String id) {
        return repository.findByIdAndIsDeletedFalseForUpdate(id);
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public List<ProductEntity> findAllActiveByIdInForUpdate(Collection<String> ids) {
        return repository.findAllByIdInAndIsDeletedFalseForUpdate(ids);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean hasActiveProductsInCategory(String categoryId) {
        return repository.existsByCategory_IdAndIsDeletedFalse(categoryId);
    }
}

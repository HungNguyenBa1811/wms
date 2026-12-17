package com.hung.wms.product.service.impl;

import com.hung.wms.product.entity.ProductEntity;
import com.hung.wms.product.repository.ProductRepository;
import com.hung.wms.product.service.ProductLookupService;
import java.util.Collection;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProductLookupServiceImpl implements ProductLookupService {
    @Autowired
    private ProductRepository repository;

    @Override
    @Transactional
    public List<String> activeIds(Collection<String> ids) {
        if (ids.isEmpty()) return List.of();
        return repository.findAllByIdInAndIsDeletedFalseForShare(ids).stream()
                .map(ProductEntity::getId).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public boolean hasActiveProductsInCategory(String categoryId) {
        return repository.existsByCategory_IdAndIsDeletedFalse(categoryId);
    }
}

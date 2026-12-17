package com.hung.wms.category.service.impl;

import com.hung.wms.category.entity.CategoryEntity;
import com.hung.wms.category.repository.CategoryRepository;
import com.hung.wms.category.service.CategoryLookupService;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CategoryLookupServiceImpl implements CategoryLookupService {
    @Autowired
    private CategoryRepository repository;

    @Override
    @Transactional(readOnly = true)
    public Optional<CategoryEntity> findActiveById(String id) {
        return repository.findByIdAndIsDeletedFalse(id);
    }
}

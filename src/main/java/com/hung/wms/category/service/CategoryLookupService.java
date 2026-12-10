package com.hung.wms.category.service;

import com.hung.wms.category.entity.CategoryEntity;
import java.util.Optional;

public interface CategoryLookupService {
    Optional<CategoryEntity> findActiveById(String id);
}

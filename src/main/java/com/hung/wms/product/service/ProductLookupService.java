package com.hung.wms.product.service;

import com.hung.wms.product.entity.ProductEntity;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ProductLookupService {
    Optional<ProductEntity> findActiveByIdForUpdate(String id);
    List<ProductEntity> findAllActiveByIdInForUpdate(Collection<String> ids);
    boolean hasActiveProductsInCategory(String categoryId);
}

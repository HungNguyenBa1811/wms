package com.hung.wms.product.service;

import java.util.Collection;
import java.util.List;

public interface ProductLookupService {
    List<String> activeIds(Collection<String> ids);
    boolean hasActiveProductsInCategory(String categoryId);
}

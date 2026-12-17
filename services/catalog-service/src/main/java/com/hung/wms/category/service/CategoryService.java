package com.hung.wms.category.service;

import com.hung.wms.category.dto.request.CategoryRequest;
import com.hung.wms.category.dto.request.CategorySearchRequest;
import com.hung.wms.category.dto.response.CategoryResponse;
import com.hung.wms.common.dto.response.PageResponse;
import org.springframework.data.domain.Pageable;

public interface CategoryService {
    CategoryResponse createCategory(CategoryRequest request);
    CategoryResponse updateCategory(String id, CategoryRequest request);
    PageResponse<CategoryResponse> findAllCategories(CategorySearchRequest request, Pageable pageable);
    CategoryResponse findCategoryById(String id);
    void deleteCategoryById(String id);
}

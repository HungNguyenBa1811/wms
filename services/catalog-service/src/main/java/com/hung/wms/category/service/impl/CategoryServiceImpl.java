package com.hung.wms.category.service.impl;

import com.hung.wms.category.dto.request.CategoryRequest;
import com.hung.wms.category.dto.request.CategorySearchRequest;
import com.hung.wms.category.dto.response.CategoryResponse;
import com.hung.wms.category.entity.CategoryEntity;
import com.hung.wms.category.mapper.CategoryMapper;
import com.hung.wms.category.repository.CategoryRepository;
import com.hung.wms.category.repository.specification.CategorySpecification;
import com.hung.wms.category.service.CategoryService;
import com.hung.wms.common.dto.response.PageResponse;
import com.hung.wms.common.exception.ResourceDuplicateException;
import com.hung.wms.common.exception.ResourceInUseException;
import com.hung.wms.common.exception.ResourceNotFoundException;
import com.hung.wms.common.repository.ConstraintViolations;
import com.hung.wms.product.service.ProductLookupService;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CategoryServiceImpl implements CategoryService {
    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private ProductLookupService productLookupService;

    @Autowired
    private CategoryMapper categoryMapper;

    @Autowired
    private ModelMapper modelMapper;

    @Override
    @Transactional
    public CategoryResponse createCategory(CategoryRequest request) {
        if (categoryRepository.existsByName(request.getName()))
            throw new ResourceDuplicateException("category.nameExists");
        return save(categoryMapper.toEntity(request));
    }

    @Override
    @Transactional
    public CategoryResponse updateCategory(String id, CategoryRequest request) {
        CategoryEntity category = categoryRepository
                .findByIdAndIsDeletedFalse(id)
                .orElseThrow(() -> new ResourceNotFoundException("category.notFound", id));
        if (request.getName() != null && categoryRepository.existsByNameAndIdNot(request.getName(), id))
            throw new ResourceDuplicateException("category.nameExists");
        modelMapper.map(request, category);
        return save(category);
    }

    // Flush now so a concurrent duplicate fails here (409) instead of at commit (500)
    private CategoryResponse save(CategoryEntity category) {
        try {
            return categoryMapper.toResponse(categoryRepository.saveAndFlush(category));
        } catch (DataIntegrityViolationException ex) {
            if (ConstraintViolations.isUniqueViolation(ex))
                throw new ResourceDuplicateException("category.nameExists");
            throw ex;
        }
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<CategoryResponse> findAllCategories(CategorySearchRequest request, Pageable pageable) {
        Page<CategoryEntity> categoryEntityPage = categoryRepository.findAll(CategorySpecification.search(request), pageable);
        return new PageResponse<>(categoryEntityPage.map(categoryMapper::toResponse));
    }

    @Override
    @Transactional(readOnly = true)
    public CategoryResponse findCategoryById(String id) {
        CategoryEntity category = categoryRepository
                .findByIdAndIsDeletedFalse(id)
                .orElseThrow(() -> new ResourceNotFoundException("category.notFound", id));
        return categoryMapper.toResponse(category);
    }

    @Override
    @Transactional
    public void deleteCategoryById(String id) {
        CategoryEntity category = categoryRepository
                .findByIdAndIsDeletedFalse(id)
                .orElseThrow(() -> new ResourceNotFoundException("category.notFound", id));
        if (productLookupService.hasActiveProductsInCategory(id))
            throw new ResourceInUseException("category.hasProducts", id);
        category.setIsDeleted(true);
        categoryRepository.save(category);
    }
}

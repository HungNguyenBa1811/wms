package com.hung.wms.product.service.impl;

import com.hung.wms.category.entity.CategoryEntity;
import com.hung.wms.category.service.CategoryLookupService;
import com.hung.wms.common.dto.response.PageResponse;
import com.hung.wms.common.exception.BadRequestException;
import com.hung.wms.common.exception.ResourceDuplicateException;
import com.hung.wms.common.exception.ResourceInUseException;
import com.hung.wms.common.exception.ResourceNotFoundException;
import com.hung.wms.inventory.service.InventoryService;
import com.hung.wms.product.dto.request.ProductRequest;
import com.hung.wms.product.dto.request.ProductSearchRequest;
import com.hung.wms.product.dto.response.ProductResponse;
import com.hung.wms.product.entity.ProductEntity;
import com.hung.wms.product.mapper.ProductMapper;
import com.hung.wms.product.repository.ProductRepository;
import com.hung.wms.product.repository.specification.ProductSpecification;
import com.hung.wms.product.service.ProductService;
import com.hung.wms.purchaseorder.service.PurchaseOrderUsageService;
import java.time.LocalDate;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProductServiceImpl implements ProductService {
    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private CategoryLookupService categoryLookupService;

    @Autowired
    private InventoryService inventoryService;

    @Autowired
    private PurchaseOrderUsageService purchaseOrderUsageService;

    @Autowired
    private ProductMapper productMapper;

    @Autowired
    private ModelMapper modelMapper;

    @Override
    @Transactional
    public ProductResponse createProduct(ProductRequest product) {
        ProductEntity productEntity = productMapper.toEntity(product);
        if (productRepository.existsByProductCode(product.getProductCode())) {
            throw new ResourceDuplicateException("Product code already exists");
        }
        if (product.getCategoryId() != null) {
            CategoryEntity category = categoryLookupService
                    .findActiveById(product.getCategoryId())
                    .orElseThrow(() -> new ResourceNotFoundException("Category not found with id: " + product.getCategoryId()));
            productEntity.setCategory(category);
        }
        if (productEntity.getImportedAt() == null)
            productEntity.setImportedAt(LocalDate.now());
        checkExpiryDate(productEntity);
        return productMapper.toResponse(productRepository.save(productEntity));
    }

    @Override
    @Transactional
    public ProductResponse updateProduct(String id, ProductRequest product) {
        ProductEntity productEntity = productRepository
                .findByIdAndIsDeletedFalseForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found with id: " + id));
        if (productRepository.existsByProductCodeAndIdNot(product.getProductCode(), id)) {
            throw new ResourceDuplicateException("Product code already exists");
        }
        modelMapper.map(product, productEntity);
        if (product.getCategoryId() != null) {
            CategoryEntity category = categoryLookupService
                    .findActiveById(product.getCategoryId())
                    .orElseThrow(() -> new ResourceNotFoundException("Category not found with id: " + product.getCategoryId()));
            productEntity.setCategory(category);
        }
        checkExpiryDate(productEntity);
        return productMapper.toResponse(productEntity);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<ProductResponse> findAllProducts(ProductSearchRequest productSearchRequest, Pageable pageable) {
        Page<ProductEntity> productEntityPage = productRepository.findAll(ProductSpecification.search(productSearchRequest), pageable);
        return new PageResponse<>(productEntityPage.map(productMapper::toResponse));
    }

    @Override
    @Transactional(readOnly = true)
    public ProductResponse findProductById(String id) {
        ProductEntity productEntity = productRepository
                .findByIdAndIsDeletedFalse(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found with id: " + id));
        return productMapper.toResponse(productEntity);
    }

    @Override
    @Transactional
    public void deleteProductById(String id) {
        ProductEntity productEntity = productRepository
                .findByIdAndIsDeletedFalseForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found with id: " + id));
        if (inventoryService.hasStockForProduct(id))
            throw new ResourceInUseException("Cannot delete product " + id + ": it still has stock in inventory");
        if (purchaseOrderUsageService.hasPendingOrdersForProduct(id))
            throw new ResourceInUseException("Cannot delete product " + id + ": it is in a pending purchase order");
        productEntity.setIsDeleted(true);
        productRepository.save(productEntity);
    }

    // The request only validates the pair when both dates are sent. Here the dates are the final values after
    // merging the request into the entity (create: importedAt defaults to today; PUT: one date may come from the DB)
    private void checkExpiryDate(ProductEntity productEntity) {
        if (productEntity.getExpiryDate() != null && productEntity.getExpiryDate().isBefore(productEntity.getImportedAt()))
            throw new BadRequestException("Expiry date must not be before imported date");
    }
}

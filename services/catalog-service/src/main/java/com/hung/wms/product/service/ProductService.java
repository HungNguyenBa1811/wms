package com.hung.wms.product.service;

import com.hung.wms.common.dto.response.PageResponse;
import com.hung.wms.product.dto.request.ProductRequest;
import com.hung.wms.product.dto.request.ProductSearchRequest;
import com.hung.wms.product.dto.response.ProductResponse;
import org.springframework.data.domain.Pageable;

public interface ProductService {
    ProductResponse createProduct(ProductRequest product);
    ProductResponse updateProduct(String id, ProductRequest product);
    PageResponse<ProductResponse> findAllProducts(ProductSearchRequest request, Pageable pageable);
    ProductResponse findProductById(String id);
    void deleteProductById(String id);
}

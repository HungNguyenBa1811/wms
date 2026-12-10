package com.hung.wms.product.mapper;

import com.hung.wms.product.dto.request.ProductRequest;
import com.hung.wms.product.dto.response.ProductResponse;
import com.hung.wms.product.entity.ProductEntity;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
public class ProductMapper {
    @Autowired
    private ModelMapper modelMapper;

    public ProductEntity toEntity(ProductRequest request) {
        return modelMapper.map(request, ProductEntity.class);
    }

    public ProductResponse toResponse(ProductEntity product) {
        return modelMapper.map(product, ProductResponse.class);
    }
}

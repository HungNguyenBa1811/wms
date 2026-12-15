package com.hung.wms.product.config;

import com.hung.wms.common.config.ModelMapperCustomizer;
import com.hung.wms.product.dto.request.ProductRequest;
import com.hung.wms.product.dto.response.ProductResponse;
import com.hung.wms.product.entity.ProductEntity;
import org.modelmapper.ModelMapper;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@Order(10)
public class ProductMappingConfig implements ModelMapperCustomizer {
    @Override
    public void customize(ModelMapper modelMapper) {
        // categoryId is resolved to a managed CategoryEntity in the service, not by the mapper
        modelMapper.typeMap(ProductRequest.class, ProductEntity.class)
                .addMappings(m -> m.skip(ProductEntity::setCategory));
        modelMapper.typeMap(ProductEntity.class, ProductResponse.class)
                .addMapping(src -> src.getCategory().getId(), ProductResponse::setCategoryId);
    }
}

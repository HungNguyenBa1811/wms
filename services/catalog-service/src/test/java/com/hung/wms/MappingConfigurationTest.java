package com.hung.wms;

import com.hung.wms.category.entity.CategoryEntity;
import com.hung.wms.product.dto.request.ProductRequest;
import com.hung.wms.product.dto.response.ProductResponse;
import com.hung.wms.product.entity.ProductEntity;
import org.junit.jupiter.api.Test;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
class MappingConfigurationTest {
    @Autowired
    private ModelMapper modelMapper;

    @Test
    void productMappingLeavesCategoryResolutionToTheServiceAndReturnsItsId() {
        ProductRequest request = new ProductRequest();
        request.setCategoryId("category-1");
        assertThat(modelMapper.map(request, ProductEntity.class).getCategory()).isNull();

        CategoryEntity category = new CategoryEntity();
        category.setId("category-1");
        ProductEntity product = new ProductEntity();
        product.setCategory(category);
        assertThat(modelMapper.map(product, ProductResponse.class).getCategoryId()).isEqualTo("category-1");
    }
}

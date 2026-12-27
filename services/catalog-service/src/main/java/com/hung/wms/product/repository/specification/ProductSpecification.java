package com.hung.wms.product.repository.specification;

import com.hung.wms.product.dto.request.ProductSearchRequest;
import com.hung.wms.product.entity.ProductEntity;
import org.springframework.data.jpa.domain.Specification;
import static com.hung.wms.common.repository.specification.SpecificationUtils.contains;
import static com.hung.wms.common.repository.specification.SpecificationUtils.equal;
import static com.hung.wms.common.repository.specification.SpecificationUtils.notDeleted;
import static com.hung.wms.common.repository.specification.SpecificationUtils.range;
import static com.hung.wms.common.repository.specification.SpecificationUtils.startsWith;

public class ProductSpecification {
    private ProductSpecification() {
    }

    public static Specification<ProductEntity> search(ProductSearchRequest request) {
        return Specification.allOf(
                notDeleted(),
                Specification.anyOf(
                        startsWith("productCode", request.getSearch()),
                        contains("name", request.getSearch())),
                contains("name", request.getName()),
                startsWith("productCode", request.getProductCode()),
                equal("category.id", request.getCategoryId()),
                range("price", request.getPriceFrom(), request.getPriceTo())
        );
    }
}

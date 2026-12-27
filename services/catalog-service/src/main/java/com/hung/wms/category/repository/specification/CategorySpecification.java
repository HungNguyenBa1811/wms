package com.hung.wms.category.repository.specification;

import com.hung.wms.category.dto.request.CategorySearchRequest;
import com.hung.wms.category.entity.CategoryEntity;
import org.springframework.data.jpa.domain.Specification;
import static com.hung.wms.common.repository.specification.SpecificationUtils.contains;
import static com.hung.wms.common.repository.specification.SpecificationUtils.notDeleted;

public class CategorySpecification {
    private CategorySpecification() {
    }

    public static Specification<CategoryEntity> search(CategorySearchRequest request) {
        return Specification.allOf(
                notDeleted(),
                Specification.anyOf(
                        contains("name", request.getSearch()),
                        contains("description", request.getSearch())),
                contains("name", request.getName()),
                contains("description", request.getDescription())
        );
    }
}

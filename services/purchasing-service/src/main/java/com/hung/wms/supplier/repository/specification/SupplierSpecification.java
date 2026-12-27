package com.hung.wms.supplier.repository.specification;

import com.hung.wms.supplier.dto.request.SupplierSearchRequest;
import com.hung.wms.supplier.entity.SupplierEntity;
import org.springframework.data.jpa.domain.Specification;
import static com.hung.wms.common.repository.specification.SpecificationUtils.contains;
import static com.hung.wms.common.repository.specification.SpecificationUtils.notDeleted;

public class SupplierSpecification {
    private SupplierSpecification() {
    }

    public static Specification<SupplierEntity> search(SupplierSearchRequest request) {
        return Specification.allOf(
                notDeleted(),
                Specification.anyOf(
                        contains("name", request.getSearch()),
                        contains("phone", request.getSearch()),
                        contains("email", request.getSearch())),
                contains("name", request.getName()),
                contains("phone", request.getPhone()),
                contains("email", request.getEmail()),
                contains("address", request.getAddress())
        );
    }
}

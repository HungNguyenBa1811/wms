package com.hung.wms.warehouse.repository.specification;

import com.hung.wms.warehouse.dto.request.WarehouseSearchRequest;
import com.hung.wms.warehouse.entity.WarehouseEntity;
import org.springframework.data.jpa.domain.Specification;
import static com.hung.wms.common.repository.specification.SpecificationUtils.contains;
import static com.hung.wms.common.repository.specification.SpecificationUtils.notDeleted;
import static com.hung.wms.common.repository.specification.SpecificationUtils.startsWith;

public class WarehouseSpecification {
    private WarehouseSpecification() {
    }

    public static Specification<WarehouseEntity> search(WarehouseSearchRequest request) {
        return Specification.allOf(
                notDeleted(),
                Specification.anyOf(
                        startsWith("warehouseCode", request.getSearch()),
                        contains("name", request.getSearch()),
                        contains("location", request.getSearch())),
                startsWith("warehouseCode", request.getWarehouseCode()),
                contains("name", request.getName()),
                contains("location", request.getLocation())
        );
    }
}

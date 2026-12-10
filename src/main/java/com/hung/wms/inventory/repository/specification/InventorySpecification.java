package com.hung.wms.inventory.repository.specification;

import com.hung.wms.inventory.dto.request.InventorySearchRequest;
import com.hung.wms.inventory.entity.InventoryEntity;
import org.springframework.data.jpa.domain.Specification;
import static com.hung.wms.common.repository.specification.SpecificationUtils.equal;

public class InventorySpecification {
    private InventorySpecification() {
    }

    public static Specification<InventoryEntity> search(InventorySearchRequest request) {
        return Specification.allOf(
                equal("warehouse.id", request.getWarehouseId()),
                equal("product.id", request.getProductId())
        );
    }
}

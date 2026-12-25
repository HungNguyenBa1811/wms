package com.hung.wms.inventory.repository.specification;

import com.hung.wms.common.util.LotNumbers;
import com.hung.wms.inventory.dto.request.InventoryLotSearchRequest;
import com.hung.wms.inventory.entity.InventoryLotEntity;
import org.springframework.data.jpa.domain.Specification;
import static com.hung.wms.common.repository.specification.SpecificationUtils.equal;
import static com.hung.wms.common.repository.specification.SpecificationUtils.lessThan;
import static com.hung.wms.common.repository.specification.SpecificationUtils.startsWith;

public class InventoryLotSpecification {
    private InventoryLotSpecification() {
    }

    public static Specification<InventoryLotEntity> search(InventoryLotSearchRequest request) {
        return Specification.allOf(
                equal("warehouse.id", request.getWarehouseId()),
                equal("productId", request.getProductId()),
                startsWith("lotNumber", LotNumbers.normalize(request.getLotNumber())),
                lessThan("expiryDate", request.getExpiryBefore())
        );
    }
}

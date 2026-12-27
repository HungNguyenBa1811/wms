package com.hung.wms.stockmovement.repository.specification;

import com.hung.wms.stockmovement.dto.request.StockMovementSearchRequest;
import com.hung.wms.stockmovement.entity.StockMovementEntity;
import org.springframework.data.jpa.domain.Specification;
import static com.hung.wms.common.repository.specification.SpecificationUtils.betweenDays;
import static com.hung.wms.common.repository.specification.SpecificationUtils.equal;

public class StockMovementSpecification {
    private StockMovementSpecification() {
    }

    public static Specification<StockMovementEntity> search(StockMovementSearchRequest request) {
        return Specification.allOf(
                equal("warehouse.id", request.getWarehouseId()),
                equal("productId", request.getProductId()),
                equal("lot.id", request.getLotId()),
                equal("movementType", request.getMovementType()),
                betweenDays("createdAt", request.getFrom(), request.getTo())
        );
    }
}

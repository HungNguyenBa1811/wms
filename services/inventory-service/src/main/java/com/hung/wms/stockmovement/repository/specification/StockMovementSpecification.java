package com.hung.wms.stockmovement.repository.specification;

import com.hung.wms.stockmovement.dto.request.StockMovementSearchRequest;
import com.hung.wms.stockmovement.entity.StockMovementEntity;
import java.time.LocalDate;
import java.time.LocalDateTime;
import org.springframework.data.jpa.domain.Specification;
import static com.hung.wms.common.repository.specification.SpecificationUtils.equal;
import static com.hung.wms.common.repository.specification.SpecificationUtils.lessThan;
import static com.hung.wms.common.repository.specification.SpecificationUtils.range;

public class StockMovementSpecification {
    private StockMovementSpecification() {
    }

    public static Specification<StockMovementEntity> search(StockMovementSearchRequest request) {
        return Specification.allOf(
                equal("warehouse.id", request.getWarehouseId()),
                equal("productId", request.getProductId()),
                equal("lot.id", request.getLotId()),
                equal("movementType", request.getMovementType()),
                range("createdAt", startOf(request.getFrom()), null),
                lessThan("createdAt", request.getTo() == null ? null : startOf(request.getTo().plusDays(1)))
        );
    }

    private static LocalDateTime startOf(LocalDate day) {
        return day == null ? null : day.atStartOfDay();
    }
}

package com.hung.wms.purchaseorder.repository.specification;

import com.hung.wms.purchaseorder.dto.request.PurchaseOrderSearchRequest;
import com.hung.wms.purchaseorder.entity.PurchaseOrderEntity;
import org.springframework.data.jpa.domain.Specification;
import static com.hung.wms.common.repository.specification.SpecificationUtils.betweenDays;
import static com.hung.wms.common.repository.specification.SpecificationUtils.equal;

public class PurchaseOrderSpecification {
    private PurchaseOrderSpecification() {
    }

    public static Specification<PurchaseOrderEntity> search(PurchaseOrderSearchRequest request) {
        return Specification.allOf(
                equal("status", request.getStatus()),
                equal("supplier.id", request.getSupplierId()),
                equal("warehouseId", request.getWarehouseId()),
                betweenDays("createdAt", request.getFrom(), request.getTo())
        );
    }
}

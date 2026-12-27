package com.hung.wms.report.repository.specification;

import com.hung.wms.report.dto.request.DailyInboundReportSearchRequest;
import com.hung.wms.report.entity.DailyInboundReportEntity;
import org.springframework.data.jpa.domain.Specification;
import static com.hung.wms.common.repository.specification.SpecificationUtils.equal;
import static com.hung.wms.common.repository.specification.SpecificationUtils.range;

public class DailyInboundReportSpecification {
    private DailyInboundReportSpecification() {
    }

    public static Specification<DailyInboundReportEntity> search(DailyInboundReportSearchRequest request) {
        return Specification.allOf(
                range("reportDate", request.getFrom(), request.getTo()),
                equal("warehouseId", request.getWarehouseId()),
                equal("productId", request.getProductId())
        );
    }
}

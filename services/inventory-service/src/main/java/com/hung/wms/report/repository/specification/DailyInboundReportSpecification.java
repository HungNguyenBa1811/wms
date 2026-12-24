package com.hung.wms.report.repository.specification;

import com.hung.wms.report.dto.request.DailyInboundReportSearchRequest;
import com.hung.wms.report.entity.DailyInboundReportEntity;
import org.springframework.data.jpa.domain.Specification;
import static com.hung.wms.common.repository.specification.SpecificationUtils.equal;

public class DailyInboundReportSpecification {
    private DailyInboundReportSpecification() {
    }

    public static Specification<DailyInboundReportEntity> search(DailyInboundReportSearchRequest request) {
        return Specification.allOf(
                equal("reportDate", request.getDate()),
                equal("warehouseId", request.getWarehouseId()),
                equal("productId", request.getProductId())
        );
    }
}

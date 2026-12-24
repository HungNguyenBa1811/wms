package com.hung.wms.report.dto.response;

import java.time.LocalDate;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class DailyInboundReportResponse {
    private LocalDate reportDate;
    private String warehouseId, productId;
    private Long totalQuantity, movementCount;
    private LocalDateTime createdAt;
}

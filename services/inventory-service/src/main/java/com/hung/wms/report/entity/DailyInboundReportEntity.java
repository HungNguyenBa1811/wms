package com.hung.wms.report.entity;

import com.hung.wms.common.entity.BaseEntity;
import jakarta.persistence.*;
import java.time.LocalDate;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(
        name = "daily_inbound_reports",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_daily_inbound_date_warehouse_product",
                columnNames = {"report_date", "warehouse_id", "product_id"})
)
public class DailyInboundReportEntity extends BaseEntity {
    @Column(name = "report_date", nullable = false)
    private LocalDate reportDate;

    @Column(name = "warehouse_id", nullable = false)
    private String warehouseId;

    @Column(name = "product_id", nullable = false)
    private String productId;

    @Column(name = "total_quantity", nullable = false)
    private Long totalQuantity;

    @Column(name = "movement_count", nullable = false)
    private Long movementCount;
}

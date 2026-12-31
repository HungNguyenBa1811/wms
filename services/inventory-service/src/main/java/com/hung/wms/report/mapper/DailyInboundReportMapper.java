package com.hung.wms.report.mapper;

import com.hung.wms.report.dto.response.DailyInboundReportResponse;
import com.hung.wms.report.entity.DailyInboundReportEntity;
import com.hung.wms.stockmovement.dto.internal.InboundTotal;
import java.time.LocalDate;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
public class DailyInboundReportMapper {
    @Autowired
    private ModelMapper modelMapper;

    public DailyInboundReportEntity toEntity(LocalDate date, InboundTotal total) {
        DailyInboundReportEntity report = new DailyInboundReportEntity();
        report.setReportDate(date);
        report.setWarehouseId(total.warehouseId());
        report.setProductId(total.productId());
        report.setTotalQuantity(total.totalQuantity());
        report.setMovementCount(total.movementCount());
        return report;
    }

    public DailyInboundReportResponse toResponse(DailyInboundReportEntity report) {
        return modelMapper.map(report, DailyInboundReportResponse.class);
    }
}

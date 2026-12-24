package com.hung.wms.report.service;

import com.hung.wms.common.dto.response.PageResponse;
import com.hung.wms.report.dto.request.DailyInboundReportSearchRequest;
import com.hung.wms.report.dto.response.DailyInboundReportResponse;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.domain.Pageable;

public interface DailyInboundReportService {
    PageResponse<DailyInboundReportResponse> findAllReports(DailyInboundReportSearchRequest request, Pageable pageable);

    List<DailyInboundReportResponse> generate(LocalDate date);
}

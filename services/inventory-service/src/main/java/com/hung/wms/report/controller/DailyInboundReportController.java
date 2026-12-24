package com.hung.wms.report.controller;

import com.hung.wms.common.dto.response.PageResponse;
import com.hung.wms.report.dto.request.DailyInboundReportSearchRequest;
import com.hung.wms.report.dto.response.DailyInboundReportResponse;
import com.hung.wms.report.service.DailyInboundReportService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.PastOrPresent;
import java.time.LocalDate;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/reports/daily-inbound")
public class DailyInboundReportController {
    @Autowired
    private DailyInboundReportService reportService;

    @GetMapping
    public ResponseEntity<PageResponse<DailyInboundReportResponse>> getReports(
            @Valid DailyInboundReportSearchRequest request,
            @PageableDefault(size = 20, sort = {"reportDate", "id"}, direction = Sort.Direction.DESC) Pageable pageable) {
        return ResponseEntity.status(HttpStatus.OK).body(reportService.findAllReports(request, pageable));
    }

    @PostMapping
    public ResponseEntity<List<DailyInboundReportResponse>> generate(
            @RequestParam @PastOrPresent @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return ResponseEntity.status(HttpStatus.OK).body(reportService.generate(date));
    }
}

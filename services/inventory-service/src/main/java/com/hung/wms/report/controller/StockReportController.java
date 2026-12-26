package com.hung.wms.report.controller;

import com.hung.wms.inventory.dto.response.StockSummaryResponse;
import com.hung.wms.report.dto.response.ExpirySummaryResponse;
import com.hung.wms.report.service.StockReportService;
import com.hung.wms.stockmovement.dto.request.InboundSummaryRequest;
import com.hung.wms.stockmovement.dto.response.InboundSummaryResponse;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/reports")
public class StockReportController {
    @Autowired
    private StockReportService stockReportService;

    @GetMapping("/inbound")
    public ResponseEntity<List<InboundSummaryResponse>> getInboundSummary(@Valid InboundSummaryRequest request) {
        return ResponseEntity.status(HttpStatus.OK).body(stockReportService.summarizeInbound(request));
    }

    @GetMapping("/stock-summary")
    public ResponseEntity<List<StockSummaryResponse>> getStockSummary(@RequestParam(required = false) String productId) {
        return ResponseEntity.status(HttpStatus.OK).body(stockReportService.summarizeStock(productId));
    }

    @GetMapping("/expiry")
    public ResponseEntity<List<ExpirySummaryResponse>> getExpirySummary(@RequestParam(required = false) String warehouseId) {
        return ResponseEntity.status(HttpStatus.OK).body(stockReportService.summarizeExpiry(warehouseId));
    }
}

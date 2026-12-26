package com.hung.wms.purchaseorder.controller;

import com.hung.wms.common.dto.request.DateRangeRequest;
import com.hung.wms.purchaseorder.dto.response.SupplierPerformanceResponse;
import com.hung.wms.purchaseorder.service.PurchaseOrderReportService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/purchase-orders/reports")
public class PurchaseOrderReportController {
    @Autowired
    private PurchaseOrderReportService reportService;

    @GetMapping("/suppliers")
    public ResponseEntity<List<SupplierPerformanceResponse>> getSupplierPerformance(@Valid DateRangeRequest request) {
        return ResponseEntity.status(HttpStatus.OK).body(reportService.summarizeSuppliers(request));
    }
}

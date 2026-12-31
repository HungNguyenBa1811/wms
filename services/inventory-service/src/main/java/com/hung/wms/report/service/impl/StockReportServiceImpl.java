package com.hung.wms.report.service.impl;

import com.hung.wms.inventory.dto.internal.ExpiryTotal;
import com.hung.wms.inventory.dto.response.StockSummaryResponse;
import com.hung.wms.inventory.service.InventoryService;
import com.hung.wms.report.dto.response.ExpirySummaryResponse;
import com.hung.wms.report.enums.ExpiryBucket;
import com.hung.wms.report.service.StockReportService;
import com.hung.wms.stockmovement.dto.request.InboundSummaryRequest;
import com.hung.wms.stockmovement.dto.response.InboundSummaryResponse;
import com.hung.wms.stockmovement.service.StockMovementService;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class StockReportServiceImpl implements StockReportService {
    @Autowired
    private StockMovementService stockMovementService;

    @Autowired
    private InventoryService inventoryService;

    @Override
    public List<InboundSummaryResponse> summarizeInbound(InboundSummaryRequest request) {
        return stockMovementService.summarizeInbound(request);
    }

    @Override
    public List<StockSummaryResponse> summarizeStock(String productId) {
        return inventoryService.summarizeByWarehouse(productId);
    }

    @Override
    public List<ExpirySummaryResponse> summarizeExpiry(String warehouseId) {
        LocalDate today = LocalDate.now();
        Map<ExpiryBucket, List<ExpiryTotal>> totals = inventoryService.sumByExpiryDate(warehouseId).stream()
                .collect(Collectors.groupingBy(total -> ExpiryBucket.of(total.expiryDate(), today)));
        return Arrays.stream(ExpiryBucket.values())
                .map(bucket -> toResponse(bucket, totals.getOrDefault(bucket, List.of())))
                .toList();
    }

    private ExpirySummaryResponse toResponse(ExpiryBucket bucket, List<ExpiryTotal> totals) {
        return new ExpirySummaryResponse(
                bucket,
                totals.stream().mapToLong(ExpiryTotal::totalQuantity).sum(),
                totals.stream().mapToLong(ExpiryTotal::lotCount).sum());
    }
}

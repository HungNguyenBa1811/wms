package com.hung.wms.report.service;

import com.hung.wms.inventory.dto.response.StockSummaryResponse;
import com.hung.wms.report.dto.response.ExpirySummaryResponse;
import com.hung.wms.stockmovement.dto.request.InboundSummaryRequest;
import com.hung.wms.stockmovement.dto.response.InboundSummaryResponse;
import java.util.List;

public interface StockReportService {
    List<InboundSummaryResponse> summarizeInbound(InboundSummaryRequest request);

    List<StockSummaryResponse> summarizeStock(String productId);

    List<ExpirySummaryResponse> summarizeExpiry(String warehouseId);
}

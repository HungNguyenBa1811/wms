package com.hung.wms.purchaseorder.service;

import com.hung.wms.common.dto.request.DateRangeRequest;
import com.hung.wms.purchaseorder.dto.response.SupplierPerformanceResponse;
import java.util.List;

public interface PurchaseOrderReportService {
    List<SupplierPerformanceResponse> summarizeSuppliers(DateRangeRequest request);
}

package com.hung.wms.purchaseorder.service.impl;

import com.hung.wms.common.dto.request.DateRangeRequest;
import com.hung.wms.purchaseorder.dto.internal.SupplierOrderTotal;
import com.hung.wms.purchaseorder.dto.internal.SupplierOrderValue;
import com.hung.wms.purchaseorder.dto.response.SupplierPerformanceResponse;
import com.hung.wms.purchaseorder.repository.PurchaseOrderRepository;
import com.hung.wms.purchaseorder.service.PurchaseOrderReportService;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PurchaseOrderReportServiceImpl implements PurchaseOrderReportService {
    private static final double SECONDS_PER_HOUR = 3600;

    @Autowired
    private PurchaseOrderRepository purchaseOrderRepository;

    @Override
    @Transactional(readOnly = true)
    public List<SupplierPerformanceResponse> summarizeSuppliers(DateRangeRequest request) {
        LocalDateTime from = request.getFrom().atStartOfDay();
        LocalDateTime to = request.getTo().plusDays(1).atStartOfDay();
        Map<String, BigDecimal> values = purchaseOrderRepository.sumValueBySupplier(from, to).stream()
                .collect(Collectors.toMap(SupplierOrderValue::supplierId, SupplierOrderValue::value));
        return purchaseOrderRepository.countBySupplier(from, to).stream()
                .map(total -> toResponse(total, values.getOrDefault(total.supplierId(), BigDecimal.ZERO)))
                .sorted(Comparator.comparing(SupplierPerformanceResponse::orderValue).reversed()
                        .thenComparing(SupplierPerformanceResponse::supplierName))
                .toList();
    }

    private SupplierPerformanceResponse toResponse(SupplierOrderTotal total, BigDecimal value) {
        Double seconds = total.averageLeadTimeSeconds();
        return new SupplierPerformanceResponse(total.supplierId(), total.supplierName(), total.orderCount(),
                total.receivedCount(), value, seconds == null ? null : seconds / SECONDS_PER_HOUR);
    }
}

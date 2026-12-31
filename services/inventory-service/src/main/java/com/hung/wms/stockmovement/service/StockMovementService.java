package com.hung.wms.stockmovement.service;

import com.hung.wms.common.dto.response.PageResponse;
import com.hung.wms.inventory.dto.internal.InboundReceipt;
import com.hung.wms.inventory.entity.InventoryLotEntity;
import com.hung.wms.stockmovement.dto.internal.InboundTotal;
import com.hung.wms.stockmovement.dto.request.InboundSummaryRequest;
import com.hung.wms.stockmovement.dto.request.StockMovementSearchRequest;
import com.hung.wms.stockmovement.dto.response.InboundSummaryResponse;
import com.hung.wms.stockmovement.dto.response.StockMovementResponse;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.springframework.data.domain.Pageable;

public interface StockMovementService {
    PageResponse<StockMovementResponse> findAllStockMovements(StockMovementSearchRequest request, Pageable pageable);
    StockMovementResponse findStockMovementById(String id);

    void recordInboundMovements(InboundReceipt receipt, Map<String, InventoryLotEntity> lotsByProduct);

    List<InboundTotal> sumInboundByDate(LocalDate date);

    List<InboundSummaryResponse> summarizeInbound(InboundSummaryRequest request);

    String exportStockMovements(StockMovementSearchRequest request);
}

package com.hung.wms.stockmovement.dto.request;

import com.hung.wms.common.dto.request.DateRangeRequest;
import com.hung.wms.stockmovement.enums.InboundGrouping;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class InboundSummaryRequest extends DateRangeRequest {
    private String warehouseId, productId;
    private InboundGrouping groupBy = InboundGrouping.DAY;
}

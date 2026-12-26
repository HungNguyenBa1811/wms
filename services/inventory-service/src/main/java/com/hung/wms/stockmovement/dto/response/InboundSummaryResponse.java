package com.hung.wms.stockmovement.dto.response;

import java.time.LocalDate;

public record InboundSummaryResponse(String key, Long totalQuantity, Long movementCount) {
    public InboundSummaryResponse(LocalDate day, Long totalQuantity, Long movementCount) {
        this(day.toString(), totalQuantity, movementCount);
    }
}

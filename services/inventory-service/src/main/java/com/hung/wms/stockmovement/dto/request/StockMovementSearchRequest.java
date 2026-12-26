package com.hung.wms.stockmovement.dto.request;

import com.hung.wms.stockmovement.enums.MovementType;
import java.time.LocalDate;
import lombok.Getter;
import lombok.Setter;
import org.springframework.format.annotation.DateTimeFormat;

@Getter
@Setter
public class StockMovementSearchRequest {
    private String warehouseId, productId, lotId;
    private MovementType movementType;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate from, to;
}

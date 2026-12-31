package com.hung.wms.inventory.dto.internal;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.util.List;

public record InboundReceipt(@NotBlank String orderId, @NotBlank String warehouseId, @NotBlank String userId,
                             @NotBlank String username, @NotEmpty List<@Valid @NotNull LotReceipt> items) {
}

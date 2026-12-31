package com.hung.wms.inventory.dto.internal;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

public record LotReceipt(@NotBlank String productId, @NotBlank @Size(max = 100) String lotNumber,
                         LocalDate expiryDate, @Positive int quantity) {
}

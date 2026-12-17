package com.hung.wms.inventory.service;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

/**
 * One received line handed to InventoryService.receive: this quantity of the product came in under this lot.
 * expiryDate null = the goods do not expire.
 */
public record LotReceipt(@NotBlank String productId, @NotBlank @Size(max = 100) String lotNumber,
                         LocalDate expiryDate, @Positive int quantity) {
}

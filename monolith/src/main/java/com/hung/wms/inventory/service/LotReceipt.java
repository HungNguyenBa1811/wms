package com.hung.wms.inventory.service;

import java.time.LocalDate;

/**
 * One received line handed to InventoryService.receive: this quantity of the product came in under this lot.
 * expiryDate null = the goods do not expire.
 */
public record LotReceipt(String productId, String lotNumber, LocalDate expiryDate, int quantity) {
}

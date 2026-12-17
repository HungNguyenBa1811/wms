package com.hung.wms.inventory.repository.custom;

import com.hung.wms.inventory.service.LotReceipt;
import java.util.List;

// Spring Data fragment: InventoryLotRepository extends this, the code lives in InventoryLotRepositoryCustomImpl
public interface InventoryLotRepositoryCustom {
    /**
     * Adds each receipt quantity to the lot row of (warehouse, product, lotNumber) and creates the row when it does
     * not exist yet, in 1 MySQL statement {@code INSERT ... ON DUPLICATE KEY UPDATE}. An existing lot keeps its
     * expiry date; the caller compares it with the received one.
     */
    void addLotQuantities(String warehouseId, List<LotReceipt> receipts);
}

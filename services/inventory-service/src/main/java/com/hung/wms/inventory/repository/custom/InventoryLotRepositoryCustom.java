package com.hung.wms.inventory.repository.custom;

import com.hung.wms.inventory.dto.internal.LotReceipt;
import java.util.List;

public interface InventoryLotRepositoryCustom {
    void addLotQuantities(String warehouseId, List<LotReceipt> receipts);
}

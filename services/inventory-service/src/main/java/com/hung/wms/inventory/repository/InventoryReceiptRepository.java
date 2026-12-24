package com.hung.wms.inventory.repository;

import com.hung.wms.common.repository.BaseRepository;
import com.hung.wms.inventory.entity.InventoryReceiptEntity;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface InventoryReceiptRepository extends BaseRepository<InventoryReceiptEntity, String> {
    // A concurrent duplicate waits here. If the first one rolls back, the key is free again
    @Modifying
    @Query(value = """
            INSERT INTO inventory_receipts (order_id, claim_id, payload)
            VALUES (:#{#receipt.orderId}, :#{#receipt.claimId}, :#{#receipt.payload})
            ON DUPLICATE KEY UPDATE order_id = order_id
            """, nativeQuery = true)
    void claim(@Param("receipt") InventoryReceiptEntity receipt);
}

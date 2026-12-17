package com.hung.wms.inventory.repository;

import com.hung.wms.common.repository.BaseRepository;
import com.hung.wms.inventory.entity.InventoryReceiptEntity;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface InventoryReceiptRepository extends BaseRepository<InventoryReceiptEntity, String> {
    // A racing duplicate waits for the original transaction. A rollback frees the key for the next attempt.
    @Modifying
    @Query(value = """
            INSERT INTO inventory_receipts (order_id, claim_id, payload)
            VALUES (:orderId, :claimId, :payload)
            ON DUPLICATE KEY UPDATE order_id = order_id
            """, nativeQuery = true)
    void claim(@Param("orderId") String orderId, @Param("claimId") String claimId, @Param("payload") String payload);
}

package com.hung.wms.inventory.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;
import lombok.Getter;

@Getter
@Entity
@Table(name = "inventory_receipts")
public class InventoryReceiptEntity {
    @Id
    @Column(name = "order_id")
    private String orderId;

    @Column(name = "claim_id", nullable = false)
    private String claimId;

    @Column(name = "payload", nullable = false, columnDefinition = "LONGTEXT")
    private String payload;

    protected InventoryReceiptEntity() {
    }

    public InventoryReceiptEntity(String orderId, String payload) {
        this.orderId = orderId;
        this.claimId = UUID.randomUUID().toString();
        this.payload = payload;
    }
}

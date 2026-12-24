package com.hung.wms.inventory.entity;

import com.hung.wms.warehouse.entity.WarehouseEntity;
import jakarta.persistence.*;
import java.time.LocalDateTime;
import org.hibernate.annotations.Formula;
import org.hibernate.annotations.Immutable;
import org.hibernate.annotations.Subselect;
import org.hibernate.annotations.Synchronize;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Immutable
@Synchronize("inventory")
@Subselect("""
        SELECT CONCAT(i.warehouse_id, ':', i.product_id) AS id,
               i.warehouse_id, i.product_id, SUM(i.quantity) AS quantity,
               MIN(i.created_at) AS created_at, MAX(i.updated_at) AS updated_at
        FROM inventory i
        GROUP BY i.warehouse_id, i.product_id
        """)
public class InventoryEntity {
    @Id
    private String id;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    // Outside GROUP BY so MySQL can page the totals first
    @Formula("""
            (SELECT l.created_by FROM inventory l
             WHERE l.warehouse_id = {alias}.warehouse_id AND l.product_id = {alias}.product_id
             ORDER BY l.created_at, l.id LIMIT 1)
            """)
    private String createdBy;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "warehouse_id", nullable = false)
    private WarehouseEntity warehouse;

    @Column(name = "product_id", nullable = false)
    private String productId;

    @Column(name = "quantity", nullable = false)
    private Long quantity;
}

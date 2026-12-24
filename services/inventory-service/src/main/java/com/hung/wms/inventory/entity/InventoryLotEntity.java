package com.hung.wms.inventory.entity;

import com.hung.wms.common.entity.BaseEntity;
import com.hung.wms.warehouse.entity.WarehouseEntity;
import jakarta.persistence.*;
import java.time.LocalDate;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(
        name = "inventory",
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_inventory_lot_warehouse_product_lot", columnNames = {"warehouse_id", "product_id", "lot_number"})
        },
        indexes = {
                @Index(name = "idx_inventory_product", columnList = "product_id"),
                @Index(name = "idx_inventory_lot_warehouse_product_expiry", columnList = "warehouse_id, product_id, expiry_date"),
                @Index(name = "idx_inventory_lot_expiry", columnList = "expiry_date")
        }
)
public class InventoryLotEntity extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "warehouse_id", nullable = false)
    private WarehouseEntity warehouse;

    @Column(name = "product_id", nullable = false)
    private String productId;

    @Column(name = "lot_number", nullable = false, length = 100)
    private String lotNumber;

    @Column(name = "expiry_date")
    private LocalDate expiryDate;

    @Column(name = "quantity", nullable = false)
    private Integer quantity;
}

package com.hung.wms.inventory.entity;

import com.hung.wms.common.entity.BaseEntity;
import com.hung.wms.product.entity.ProductEntity;
import com.hung.wms.warehouse.entity.WarehouseEntity;
import jakarta.persistence.*;
import java.time.LocalDate;
import lombok.Getter;
import lombok.Setter;

/**
 * Lot (lô hàng): the part of the stock of one product in one warehouse that came in with the same lot number and
 * shares one expiry date. Created / increased by receive (InventoryLotRepositoryCustom.addLotQuantities).
 * Invariant: for each (warehouse, product), the sum of lot quantities equals InventoryEntity.quantity, which stays
 * as the total so stock checks and GET /inventory do not have to sum lots.
 */
@Getter
@Setter
@Entity
@Table(
        name = "inventory_lots",
        uniqueConstraints = {
                // Upsert key: receiving the same lot number again adds to the same row
                @UniqueConstraint(name = "uk_inventory_lot_warehouse_product_lot", columnNames = {"warehouse_id", "product_id", "lot_number"})
        },
        indexes = {
                // FEFO (first expired, first out): lots of one product in one warehouse ordered by expiry date
                @Index(name = "idx_inventory_lot_warehouse_product_expiry", columnList = "warehouse_id, product_id, expiry_date"),
                // GET /inventory-lots?expiryBefore=...: lots about to expire across warehouses / products
                @Index(name = "idx_inventory_lot_expiry", columnList = "expiry_date")
        }
)
public class InventoryLotEntity extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "warehouse_id", nullable = false)
    private WarehouseEntity warehouse;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    private ProductEntity product;

    // Lot / batch number printed by the manufacturer or given at receive
    @Column(name = "lot_number", nullable = false, length = 100)
    private String lotNumber;

    // Expiry date (hạn sử dụng), null = the goods of this lot do not expire
    @Column(name = "expiry_date")
    private LocalDate expiryDate;

    @Column(name = "quantity", nullable = false)
    private Integer quantity;
}

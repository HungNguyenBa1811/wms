package com.hung.wms.warehouse.entity;

import com.hung.wms.common.entity.SoftDeleteEntity;
import com.hung.wms.inventory.entity.InventoryEntity;
import com.hung.wms.purchaseorder.entity.PurchaseOrderEntity;
import com.hung.wms.stockmovement.entity.StockMovementEntity;
import jakarta.persistence.*;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "warehouses")
public class WarehouseEntity extends SoftDeleteEntity {
    @Column(name = "warehouse_code", unique = true, nullable = false)
    private String warehouseCode;

    @Column(name = "name", nullable = false)
    private String name;

    @Column(name = "location", nullable = false)
    private String location;

    @OneToMany(mappedBy = "warehouse")
    private List<InventoryEntity> inventories = new ArrayList<>();

    @OneToMany(mappedBy = "warehouse")
    private List<PurchaseOrderEntity> purchaseOrders = new ArrayList<>();

    @OneToMany(mappedBy = "warehouse")
    private List<StockMovementEntity> stockMovements = new ArrayList<>();
}

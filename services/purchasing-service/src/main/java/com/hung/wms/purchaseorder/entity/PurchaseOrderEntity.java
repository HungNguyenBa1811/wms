package com.hung.wms.purchaseorder.entity;

import com.hung.wms.common.entity.BaseEntity;
import com.hung.wms.purchaseorder.enums.PurchaseOrderStatus;
import com.hung.wms.supplier.entity.SupplierEntity;
import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(
        name = "purchase_orders",
        indexes = {
                // GET /purchase-orders: ORDER BY created_at DESC LIMIT n (also the subquery of the @EntityGraph page query)
                @Index(name = "idx_purchase_order_created", columnList = "created_at"),
                // GET /purchase-orders?status=...: filter + sort from the same index
                @Index(name = "idx_purchase_order_status_created", columnList = "status, created_at"),
                // Warehouse deletion checks for open orders, including RECEIVING.
                @Index(name = "idx_purchase_order_warehouse_status", columnList = "warehouse_id, status")
        }
)
public class PurchaseOrderEntity extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "supplier_id", nullable = false)
    private SupplierEntity supplier;

    @Column(name = "warehouse_id", nullable = false)
    private String warehouseId;

    // Frozen only while RECEIVING. Cleared after acknowledgement or a definitive lot rejection.
    @Column(name = "pending_receipt", columnDefinition = "LONGTEXT")
    private String pendingReceipt;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private PurchaseOrderStatus status;

    @Column(name = "received_at")
    private LocalDateTime receivedAt;

    // Who received the PO: users live in identity-service (schema wms_identity), so no FK here.
    // Id and username are copied from the JWT at receive time; username kept so GET does not need identity-service
    @Column(name = "received_by_id")
    private String receivedById;

    @Column(name = "received_by_username")
    private String receivedByUsername;

    @OneToMany(mappedBy = "purchaseOrder", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<PurchaseOrderItemEntity> purchaseOrderItems = new ArrayList<>();
}

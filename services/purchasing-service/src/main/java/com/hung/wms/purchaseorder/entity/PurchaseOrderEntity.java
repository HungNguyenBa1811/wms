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
import org.hibernate.annotations.ColumnDefault;

@Getter
@Setter
@Entity
@Table(
        name = "purchase_orders",
        indexes = {
                @Index(name = "idx_purchase_order_created", columnList = "created_at"),
                @Index(name = "idx_purchase_order_status_created", columnList = "status, created_at"),
                @Index(name = "idx_purchase_order_warehouse_status", columnList = "warehouse_id, status")
        }
)
public class PurchaseOrderEntity extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "supplier_id", nullable = false)
    private SupplierEntity supplier;

    @Column(name = "warehouse_id", nullable = false)
    private String warehouseId;

    // Set only while RECEIVING
    @Column(name = "pending_receipt", columnDefinition = "LONGTEXT")
    private String pendingReceipt;

    @ColumnDefault("0")
    @Column(name = "retry_count", nullable = false)
    private int retryCount;

    // Null while RECEIVING: no automatic attempt left, someone has to check the order
    @Column(name = "next_retry_at")
    private LocalDateTime nextRetryAt;

    @Column(name = "last_error", columnDefinition = "TEXT")
    private String lastError;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private PurchaseOrderStatus status;

    @Column(name = "received_at")
    private LocalDateTime receivedAt;

    @Column(name = "received_by_id")
    private String receivedById;

    @Column(name = "received_by_username")
    private String receivedByUsername;

    @OneToMany(mappedBy = "purchaseOrder", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("lineNumber, createdAt, id")
    private List<PurchaseOrderItemEntity> purchaseOrderItems = new ArrayList<>();
}

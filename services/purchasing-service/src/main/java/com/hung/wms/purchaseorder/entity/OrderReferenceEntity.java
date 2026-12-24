package com.hung.wms.purchaseorder.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
@Entity
@Table(name = "order_references", indexes = @Index(name = "idx_order_reference", columnList = "reference"))
public class OrderReferenceEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @Column(name = "reference", nullable = false)
    private String reference;

    @Column(name = "expires_at", nullable = false)
    private LocalDateTime expiresAt;

    public OrderReferenceEntity(String reference, LocalDateTime expiresAt) {
        this.reference = reference;
        this.expiresAt = expiresAt;
    }
}

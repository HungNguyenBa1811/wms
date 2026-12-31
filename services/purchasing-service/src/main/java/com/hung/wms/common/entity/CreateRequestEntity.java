package com.hung.wms.common.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@NoArgsConstructor
@Entity
@Table(name = "create_requests")
public class CreateRequestEntity {
    @Id
    private String id;

    @Column(name = "payload", nullable = false, columnDefinition = "LONGTEXT")
    private String payload;

    // Null only inside the transaction that is creating the record
    @Setter
    @Column(name = "resource_id")
    private String resourceId;
}

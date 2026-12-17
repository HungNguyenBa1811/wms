package com.hung.wms.product.entity;

import com.hung.wms.category.entity.CategoryEntity;
import com.hung.wms.common.entity.SoftDeleteEntity;
import jakarta.persistence.*;
import java.math.BigDecimal;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(
        name = "products",
        indexes = {
                // GET /products: WHERE is_deleted = 0 ORDER BY created_at DESC LIMIT n reads the index in order, no filesort
                @Index(name = "idx_product_deleted_created", columnList = "is_deleted, created_at")
        }
)
public class ProductEntity extends SoftDeleteEntity {
    @Column(name = "product_code", unique = true, nullable = false)
    private String productCode;

    @Column(name = "name", nullable = false)
    private String name;

    @Column(name = "description")
    private String description;

    @Column(name = "price", precision = 15, scale = 2, nullable = false)
    private BigDecimal price;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "category_id", nullable = false)
    private CategoryEntity category;
}

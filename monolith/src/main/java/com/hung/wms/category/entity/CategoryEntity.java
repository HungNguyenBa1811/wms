package com.hung.wms.category.entity;

import com.hung.wms.common.entity.SoftDeleteEntity;
import com.hung.wms.product.entity.ProductEntity;
import jakarta.persistence.*;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(
        name = "categories",
        indexes = {
                // GET list: WHERE is_deleted = 0 ORDER BY created_at DESC LIMIT n, same as products
                @Index(name = "idx_category_deleted_created", columnList = "is_deleted, created_at")
        }
)
public class CategoryEntity extends SoftDeleteEntity {
    @Column(name = "name", unique = true, nullable = false)
    private String name;

    @Column(name = "description")
    private String description;

    @OneToMany(mappedBy = "category")
    private List<ProductEntity> products = new ArrayList<>();
}

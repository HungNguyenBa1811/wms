package com.hung.wms.user.entity;

import com.hung.wms.common.entity.BaseEntity;
import com.hung.wms.stockmovement.entity.StockMovementEntity;
import com.hung.wms.user.enums.Role;
import jakarta.persistence.*;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "users")
public class UserEntity extends BaseEntity {
    @Column(name = "username", unique = true, nullable = false)
    private String username;

    @Column(name = "email", unique = true, nullable = false)
    private String email;

    @Column(name = "password", nullable = false)
    private String password;

    @Enumerated(EnumType.STRING)
    @Column(name = "role", nullable = false)
    private Role role;

    @OneToMany(mappedBy = "performedBy", fetch = FetchType.LAZY)
    private List<StockMovementEntity> stockMovements = new ArrayList<>();
}

package com.hung.wms.identity.user.entity;

import com.hung.wms.identity.common.entity.BaseEntity;
import com.hung.wms.identity.user.enums.Role;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.ColumnDefault;
import org.hibernate.annotations.DynamicUpdate;

@Getter
@Setter
@Entity
@DynamicUpdate // A password change must not undo a lock made at the same time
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

    @ColumnDefault("false")
    @Column(name = "is_locked", nullable = false)
    private boolean locked;
}

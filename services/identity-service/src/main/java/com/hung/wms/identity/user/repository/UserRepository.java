package com.hung.wms.identity.user.repository;

import com.hung.wms.identity.common.repository.BaseRepository;
import com.hung.wms.identity.user.entity.UserEntity;
import com.hung.wms.identity.user.enums.Role;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;

@Repository
public interface UserRepository extends BaseRepository<UserEntity, String> {
    Optional<UserEntity> findById(String id);

    Optional<UserEntity> findByUsername(String username);

    Page<UserEntity> findAllByRole(Role role, Pageable pageable);

    Page<UserEntity> findAllByRoleNot(Role role, Pageable pageable);

    boolean existsByUsername(String username);

    boolean existsByEmail(String email);
}

package com.hung.wms.identity.user.service;

import com.hung.wms.identity.user.entity.UserEntity;
import java.util.Optional;

public interface UserService {

    boolean existsByUsername(String username);
    boolean existsByEmail(String email);
    Optional<UserEntity> findByUsername(String username);
    UserEntity save(UserEntity user);

}

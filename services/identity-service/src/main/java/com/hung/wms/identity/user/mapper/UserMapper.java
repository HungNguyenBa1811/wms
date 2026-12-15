package com.hung.wms.identity.user.mapper;

import com.hung.wms.identity.auth.dto.request.RegisterRequest;
import com.hung.wms.identity.user.dto.response.UserResponse;
import com.hung.wms.identity.user.entity.UserEntity;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
public class UserMapper {
    @Autowired
    private ModelMapper modelMapper;

    // password is copied as plain text here; the service hashes it before saving
    public UserEntity toEntity(RegisterRequest request) {
        return modelMapper.map(request, UserEntity.class);
    }

    public UserResponse toResponse(UserEntity user) {
        return modelMapper.map(user, UserResponse.class);
    }
}

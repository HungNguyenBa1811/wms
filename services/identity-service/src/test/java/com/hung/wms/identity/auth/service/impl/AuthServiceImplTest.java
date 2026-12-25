package com.hung.wms.identity.auth.service.impl;

import com.hung.wms.common.exception.BadRequestException;
import com.hung.wms.identity.auth.dto.request.ChangePasswordRequest;
import com.hung.wms.identity.user.entity.UserEntity;
import com.hung.wms.identity.user.service.UserService;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("AuthServiceImpl: đổi mật khẩu")
class AuthServiceImplTest {
    @Mock
    private UserService userService;

    @Spy
    private PasswordEncoder passwordEncoder = new BCryptPasswordEncoder(4);

    @InjectMocks
    private AuthServiceImpl authService;

    private UserEntity user;

    @BeforeEach
    void setUp() {
        user = new UserEntity();
        user.setPassword(passwordEncoder.encode("old-password"));
        when(userService.findByUsername("staff")).thenReturn(Optional.of(user));
    }

    @Test
    @DisplayName("đúng mật khẩu cũ -> lưu hash của mật khẩu mới")
    void changesPassword() {
        authService.changePassword("staff", request("old-password"));

        assertThat(passwordEncoder.matches("new-password", user.getPassword())).isTrue();
        verify(userService).save(user);
    }

    @Test
    @DisplayName("sai mật khẩu cũ -> 400, không lưu")
    void rejectsWrongCurrentPassword() {
        assertThatThrownBy(() -> authService.changePassword("staff", request("wrong")))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("Current password is incorrect");

        assertThat(passwordEncoder.matches("old-password", user.getPassword())).isTrue();
        verify(userService, never()).save(any());
    }

    private ChangePasswordRequest request(String currentPassword) {
        ChangePasswordRequest request = new ChangePasswordRequest();
        request.setCurrentPassword(currentPassword);
        request.setNewPassword("new-password");
        return request;
    }
}

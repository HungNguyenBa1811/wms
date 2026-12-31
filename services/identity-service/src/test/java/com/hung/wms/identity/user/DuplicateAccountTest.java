package com.hung.wms.identity.user;

import com.hung.wms.common.exception.ResourceDuplicateException;
import com.hung.wms.identity.auth.dto.request.RegisterRequest;
import com.hung.wms.identity.auth.service.AuthService;
import com.hung.wms.identity.user.service.UserService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doReturn;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class DuplicateAccountTest {
    @Autowired
    private AuthService auth;
    @MockitoSpyBean
    private UserService users;

    @Test
    void anAccountCreatedAfterTheCheckIsStillADuplicate() {
        doReturn(false).when(users).existsByUsername(anyString());
        doReturn(false).when(users).existsByEmail(anyString());
        auth.register(request());

        assertThatThrownBy(() -> auth.register(request()))
                .isInstanceOf(ResourceDuplicateException.class).hasMessage("account.exists");
    }

    private static RegisterRequest request() {
        RegisterRequest request = new RegisterRequest();
        request.setUsername("lan");
        request.setEmail("lan@example.com");
        request.setPassword("password-1");
        return request;
    }
}

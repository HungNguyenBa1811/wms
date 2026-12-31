package com.hung.wms.identity.auth.controller;

import com.hung.wms.common.security.AuthenticatedUser;
import com.hung.wms.identity.auth.dto.request.ChangePasswordRequest;
import com.hung.wms.identity.auth.dto.request.LoginRequest;
import com.hung.wms.identity.auth.dto.request.RegisterRequest;
import com.hung.wms.identity.auth.dto.response.TokenResponse;
import com.hung.wms.identity.auth.service.AuthService;
import com.hung.wms.common.exception.ResourceDuplicateException;
import com.hung.wms.identity.web.ControllerSliceTestSupport;
import com.hung.wms.identity.user.dto.response.UserResponse;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import static org.hamcrest.Matchers.startsWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Login is public, register needs ADMIN
@WebMvcTest(AuthController.class)
@DisplayName("AuthController (@WebMvcTest)")
class AuthControllerTest extends ControllerSliceTestSupport {
    private static final String REGISTER_BODY = """
            {"username": "new.user", "email": "new@example.com", "password": "password123"}
            """;

    @MockitoBean
    private AuthService authService;

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("POST /api/auth/register -> 201, không trả password")
    void register() throws Exception {
        // given
        UserResponse user = new UserResponse();
        user.setId("user-1");
        user.setUsername("new.user");
        user.setRole("WAREHOUSE_STAFF");
        when(authService.register(any(RegisterRequest.class))).thenReturn(user);

        // when / then
        mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(REGISTER_BODY))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.username").value("new.user"))
                .andExpect(jsonPath("$.role").value("WAREHOUSE_STAFF"))
                .andExpect(jsonPath("$.password").doesNotExist());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("POST /api/auth/register trùng username -> 409")
    void registerDuplicate() throws Exception {
        // given
        when(authService.register(any(RegisterRequest.class)))
                .thenThrow(new ResourceDuplicateException("username.exists", "new.user"));

        // when / then
        mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(REGISTER_BODY))
                .andExpect(errorResponse(409, "Username already exists: new.user", "/api/auth/register"));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("POST /api/auth/register password quá 72 byte UTF-8 -> 400")
    void registerPasswordTooLong() throws Exception {
        // given: 40 Vietnamese characters = 80 bytes in UTF-8
        String password = "ậ".repeat(40);
        String body = "{\"username\": \"new.user\", \"email\": \"new@example.com\", \"password\": \"" + password + "\"}";

        // when / then
        mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(errorResponse(400, "Validation failed", "/api/auth/register"))
                .andExpect(jsonPath("$.detail[0]").value(startsWith("password: Password must be at most 72 bytes")));
        verifyNoInteractions(authService);
    }

    @Test
    @DisplayName("POST /api/auth/register không token -> 401")
    void registerWithoutToken() throws Exception {
        mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(REGISTER_BODY))
                .andExpect(errorResponse(401, "Authentication is required", "/api/auth/register"));
        verifyNoInteractions(authService);
    }

    @Test
    @WithMockUser(roles = "WAREHOUSE_STAFF")
    @DisplayName("POST /api/auth/register bằng WAREHOUSE_STAFF -> 403")
    void registerAsStaff() throws Exception {
        mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(REGISTER_BODY))
                .andExpect(errorResponse(403, "You do not have permission to access this resource", "/api/auth/register"));
        verifyNoInteractions(authService);
    }

    @Test
    @DisplayName("POST /api/auth/login -> 200 TokenResponse tokenType Bearer")
    void login() throws Exception {
        // given
        TokenResponse token = new TokenResponse();
        token.setAccessToken("jwt-token");
        when(authService.login(any(LoginRequest.class))).thenReturn(token);

        // when / then
        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\": \"admin\", \"password\": \"admin\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").value("jwt-token"))
                .andExpect(jsonPath("$.tokenType").value("Bearer"));
    }

    @Test
    @DisplayName("POST /api/auth/login sai password -> 401 message cố định")
    void loginBadCredentials() throws Exception {
        // given
        when(authService.login(any(LoginRequest.class))).thenThrow(new BadCredentialsException("Bad credentials"));

        // when / then
        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\": \"admin\", \"password\": \"wrong\"}"))
                .andExpect(errorResponse(401, "Invalid username or password", "/api/auth/login"));
    }

    @Test
    @DisplayName("POST /api/auth/login thiếu password -> 400")
    void loginMissingPassword() throws Exception {
        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content("{\"username\": \"admin\"}"))
                .andExpect(errorResponse(400, "Validation failed", "/api/auth/login"))
                .andExpect(jsonPath("$.detail[0]").value("password: Password is required"));
        verifyNoInteractions(authService);
    }

    @Test
    @DisplayName("PUT /api/auth/password -> 204, đổi cho đúng user trong token")
    void changePassword() throws Exception {
        mockMvc.perform(put("/api/auth/password").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"currentPassword\": \"staff\", \"newPassword\": \"password123\"}")
                        .with(authentication(UsernamePasswordAuthenticationToken.authenticated(
                                new AuthenticatedUser("user-2", "staff", "WAREHOUSE_STAFF"), null,
                                AuthorityUtils.createAuthorityList("ROLE_WAREHOUSE_STAFF")))))
                .andExpect(status().isNoContent());
        verify(authService).changePassword(eq("staff"), any(ChangePasswordRequest.class));
    }

    @Test
    @WithMockUser
    @DisplayName("PUT /api/auth/password mật khẩu mới quá ngắn -> 400")
    void changePasswordTooShort() throws Exception {
        mockMvc.perform(put("/api/auth/password").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"currentPassword\": \"staff\", \"newPassword\": \"short\"}"))
                .andExpect(errorResponse(400, "Validation failed", "/api/auth/password"));
        verifyNoInteractions(authService);
    }

    @Test
    @DisplayName("PUT /api/auth/password không token -> 401")
    void changePasswordWithoutToken() throws Exception {
        mockMvc.perform(put("/api/auth/password").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"currentPassword\": \"staff\", \"newPassword\": \"password123\"}"))
                .andExpect(errorResponse(401, "Authentication is required", "/api/auth/password"));
        verifyNoInteractions(authService);
    }
}

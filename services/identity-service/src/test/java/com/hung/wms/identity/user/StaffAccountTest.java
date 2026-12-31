package com.hung.wms.identity.user;

import com.hung.wms.identity.user.entity.UserEntity;
import com.hung.wms.identity.user.enums.Role;
import com.hung.wms.identity.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
@WithMockUser(roles = "ADMIN")
class StaffAccountTest {
    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private UserRepository users;
    @Autowired
    private PasswordEncoder passwordEncoder;

    private String staffId;
    private String adminId;

    @BeforeEach
    void accounts() {
        staffId = account("lan", Role.WAREHOUSE_STAFF);
        adminId = account("boss", Role.ADMIN);
    }

    @Test
    void listsStaffOnlyAndNeverThePassword() throws Exception {
        mockMvc.perform(get("/api/auth/staff")).andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].username", contains("lan")))
                .andExpect(jsonPath("$.content[0].locked").value(false))
                .andExpect(jsonPath("$.content[0].password").doesNotExist());
    }

    @Test
    void registerChangeRoleAndFilterStaff() throws Exception {
        send(post("/api/auth/register"), """
                {"username":"buyer","email":"buyer@example.com","password":"password-1","role":"PURCHASING_STAFF"}
                """).andExpect(status().isCreated()).andExpect(jsonPath("$.role").value("PURCHASING_STAFF"));
        send(post("/api/auth/register"), """
                {"username":"legacy","email":"legacy@example.com","password":"password-1"}
                """).andExpect(status().isCreated()).andExpect(jsonPath("$.role").value("WAREHOUSE_STAFF"));
        send(put("/api/auth/staff/" + staffId + "/role"), """
                {"role":"MANAGER"}
                """).andExpect(status().isOk()).andExpect(jsonPath("$.role").value("MANAGER"))
                .andExpect(jsonPath("$.password").doesNotExist());
        mockMvc.perform(get("/api/auth/staff").param("role", "MANAGER"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content[*].username", contains("lan")));
        mockMvc.perform(get("/api/auth/staff")).andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].username", contains("buyer", "lan", "legacy")));
    }

    @Test
    void rejectsAdminAndUnknownRoles() throws Exception {
        for (String role : new String[]{"ADMIN", "STAFF", "OTHER"}) {
            send(post("/api/auth/register"), """
                    {"username":"invalid","email":"invalid@example.com","password":"password-1","role":"%s"}
                    """.formatted(role)).andExpect(status().isBadRequest());
            send(put("/api/auth/staff/" + staffId + "/role"), """
                    {"role":"%s"}
                    """.formatted(role)).andExpect(status().isBadRequest());
            mockMvc.perform(get("/api/auth/staff").param("role", role)).andExpect(status().isBadRequest());
        }
        send(put("/api/auth/staff/" + adminId + "/role"), """
                {"role":"MANAGER"}
                """).andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(roles = "MANAGER")
    void managerCannotManageAccounts() throws Exception {
        mockMvc.perform(get("/api/auth/staff")).andExpect(status().isForbidden());
        send(put("/api/auth/staff/" + staffId + "/role"), """
                {"role":"MANAGER"}
                """).andExpect(status().isForbidden());
        send(post("/api/auth/register"), """
                {"username":"buyer","email":"buyer@example.com","password":"password-1","role":"PURCHASING_STAFF"}
                """).andExpect(status().isForbidden());
    }

    @Test
    void aLockedAccountCannotSignInUntilItIsUnlocked() throws Exception {
        send(put("/api/auth/staff/" + staffId + "/lock"), "{\"locked\":true}").andExpect(jsonPath("$.locked").value(true));
        login("lan", "password-1").andExpect(status().isForbidden());
        login("lan", "wrong-password").andExpect(status().isUnauthorized());

        send(put("/api/auth/staff/" + staffId + "/lock"), "{\"locked\":false}").andExpect(status().isOk());
        login("lan", "password-1").andExpect(status().isOk());
    }

    @Test
    void aResetReplacesTheOldPassword() throws Exception {
        send(put("/api/auth/staff/" + staffId + "/password"), "{\"newPassword\":\"short\"}").andExpect(status().isBadRequest());
        send(put("/api/auth/staff/" + staffId + "/password"), "{\"newPassword\":\"password-2\"}").andExpect(status().isNoContent());
        login("lan", "password-1").andExpect(status().isUnauthorized());
        login("lan", "password-2").andExpect(status().isOk());
    }

    @Test
    void adminAccountsCannotBeChangedHere() throws Exception {
        send(put("/api/auth/staff/" + adminId + "/lock"), "{\"locked\":true}").andExpect(status().isNotFound());
        send(put("/api/auth/staff/" + adminId + "/password"), "{\"newPassword\":\"password-2\"}").andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(roles = "WAREHOUSE_STAFF")
    void staffCannotManageAccounts() throws Exception {
        mockMvc.perform(get("/api/auth/staff")).andExpect(status().isForbidden());
        send(put("/api/auth/staff/" + staffId + "/lock"), "{\"locked\":true}").andExpect(status().isForbidden());
    }

    private String account(String username, Role role) {
        UserEntity user = new UserEntity();
        user.setUsername(username);
        user.setEmail(username + "@example.com");
        user.setPassword(passwordEncoder.encode("password-1"));
        user.setRole(role);
        return users.saveAndFlush(user).getId();
    }

    private ResultActions login(String username, String password) throws Exception {
        return send(post("/api/auth/login"), "{\"username\":\"" + username + "\",\"password\":\"" + password + "\"}");
    }

    private ResultActions send(MockHttpServletRequestBuilder request, String body) throws Exception {
        return mockMvc.perform(request.contentType(MediaType.APPLICATION_JSON).content(body));
    }
}

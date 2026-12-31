package com.hung.wms.gateway;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Keeps the real lb:// routes with Eureka turned off, so no service has an instance. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DisplayName("API Gateway: service chưa có instance nào")
class ServiceWithoutInstanceTest {
    @Autowired
    private MockMvc mockMvc;

    @Test
    @DisplayName("Eureka không có instance -> 503 ErrorResponse theo ngôn ngữ, không phải 500")
    void noInstanceReturnsServiceUnavailable() throws Exception {
        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.status").value(503))
                .andExpect(jsonPath("$.message").value("Downstream service is unavailable"))
                .andExpect(jsonPath("$.path").value("/api/auth/login"));
        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content("{}")
                        .header("Accept-Language", "vi"))
                .andExpect(jsonPath("$.message").value("Dịch vụ phía sau hiện không phản hồi"));
    }
}

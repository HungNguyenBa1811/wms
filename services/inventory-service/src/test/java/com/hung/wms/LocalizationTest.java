package com.hung.wms;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@WithMockUser(roles = "ADMIN")
class LocalizationTest {
    @Autowired
    private MockMvc mockMvc;

    @Test
    @DisplayName("lỗi nghiệp vụ và lỗi validate theo Accept-Language")
    void translatesErrors() throws Exception {
        assertMessage(get("/api/warehouses/missing"), "Warehouse not found with id: missing", "Không tìm thấy kho có id: missing");
        assertMessage(get("/api/warehouses").param("sort", "nope"), "Invalid sort field: nope", "Không thể sắp xếp theo trường: nope");
        mockMvc.perform(get("/api/reports/inbound").param("from", "abc").param("to", "2026-12-20").header("Accept-Language", "vi"))
                .andExpect(jsonPath("$.message").value("Dữ liệu không hợp lệ"))
                .andExpect(jsonPath("$.detail[0]").value("from: giá trị 'abc' không hợp lệ"));
    }

    @Test
    @DisplayName("lỗi do Spring tự sinh cũng được dịch")
    void translatesSpringErrors() throws Exception {
        assertMessage(post("/api/stock-movements"), "Method 'POST' is not supported.", "Không hỗ trợ phương thức 'POST'.");
        assertMessage(post("/api/reports/daily-inbound"), "Required parameter 'date' is not present.", "Thiếu tham số bắt buộc 'date'.");
        assertMessage(post("/api/reports/daily-inbound").param("date", "abc"),
                "Failed to convert 'date' with value: 'abc'", "Giá trị 'abc' của 'date' không hợp lệ");
        assertMessage(get("/api/nope"), "No static resource api/nope.", "Không tìm thấy đường dẫn api/nope.");
    }

    @Test
    @DisplayName("tiêu đề cột CSV theo Accept-Language")
    void translatesCsvHeader() throws Exception {
        String csv = mockMvc.perform(get("/api/stock-movements/export").header("Accept-Language", "vi"))
                .andReturn().getResponse().getContentAsString();
        assertThat(csv.lines()).first()
                .isEqualTo("\uFEFFNgày,Kho,ID sản phẩm,Lô,Hạn sử dụng,Số lượng,Lý do,Người thực hiện");
    }

    private void assertMessage(MockHttpServletRequestBuilder request, String english, String vietnamese) throws Exception {
        mockMvc.perform(request).andExpect(jsonPath("$.message").value(english));
        mockMvc.perform(request.header("Accept-Language", "vi-VN")).andExpect(jsonPath("$.message").value(vietnamese));
    }
}

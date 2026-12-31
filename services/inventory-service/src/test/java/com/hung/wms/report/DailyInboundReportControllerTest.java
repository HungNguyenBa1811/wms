package com.hung.wms.report;

import com.hung.wms.common.web.ControllerSliceTestSupport;
import com.hung.wms.report.controller.DailyInboundReportController;
import com.hung.wms.report.service.DailyInboundReportService;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(DailyInboundReportController.class)
@WithMockUser(roles = "ADMIN")
class DailyInboundReportControllerTest extends ControllerSliceTestSupport {
    private static final String PATH = "/api/reports/daily-inbound";

    @MockitoBean
    private DailyInboundReportService reports;

    @Test
    void adminRebuildsOneDay() throws Exception {
        when(reports.generate(LocalDate.of(2026, 12, 20))).thenReturn(List.of());
        mockMvc.perform(post(PATH).param("date", "2026-12-20")).andExpect(status().isOk());
        verify(reports).generate(LocalDate.of(2026, 12, 20));
    }

    @Test
    void futureOrMissingDateIsRejected() throws Exception {
        mockMvc.perform(post(PATH).param("date", LocalDate.now().plusDays(1).toString())).andExpect(status().isBadRequest());
        mockMvc.perform(post(PATH)).andExpect(status().isBadRequest());
        verifyNoInteractions(reports);
    }

    @Test
    @WithMockUser(roles = "WAREHOUSE_STAFF")
    void staffCannotRebuild() throws Exception {
        mockMvc.perform(post(PATH).param("date", "2026-12-20")).andExpect(status().isForbidden());
        verifyNoInteractions(reports);
    }
}

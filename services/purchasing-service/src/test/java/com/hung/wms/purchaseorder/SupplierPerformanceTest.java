package com.hung.wms.purchaseorder;

import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
@WithMockUser(roles = "STAFF")
class SupplierPerformanceTest {
    private static final LocalDateTime NOON = LocalDateTime.of(2026, 12, 20, 12, 0);

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void anOrderWithSeveralItemsCountsOnceAndOpenOrdersDoNotChangeTheLeadTime() throws Exception {
        supplier("s-1", "Small");
        supplier("s-2", "Big");
        order("o-1", "s-1", NOON, NOON.plusHours(10), 2);
        order("o-2", "s-1", NOON, NOON.plusHours(20), 1);
        order("o-3", "s-1", NOON, null, 1);
        order("o-4", "s-2", NOON, null, 9);
        order("o-5", "s-2", NOON.plusDays(1), NOON.plusDays(9), 9);

        mockMvc.perform(get("/api/purchase-orders/reports/suppliers").param("from", "2026-12-20").param("to", "2026-12-20"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].supplierName", contains("Big", "Small")))
                .andExpect(jsonPath("$[*].orderCount", contains(1, 3)))
                .andExpect(jsonPath("$[*].receivedCount", contains(0, 2)))
                .andExpect(jsonPath("$[*].orderValue", contains(90.0, 40.0)))
                .andExpect(jsonPath("$[0].averageLeadTimeHours").isEmpty())
                .andExpect(jsonPath("$[1].averageLeadTimeHours").value(15.0));
    }

    private void supplier(String id, String name) {
        jdbc.update("INSERT INTO suppliers (id, name, is_deleted, created_at) VALUES (?, ?, FALSE, NOW())", id, name);
    }

    private void order(String id, String supplier, LocalDateTime created, LocalDateTime received, int items) {
        jdbc.update("INSERT INTO purchase_orders (id, supplier_id, warehouse_id, status, retry_count, created_at, received_at) VALUES (?, ?, 'w-1', ?, 0, ?, ?)",
                id, supplier, received == null ? "PENDING" : "RECEIVED", created, received);
        for (int i = 0; i < items; i++)
            jdbc.update("INSERT INTO purchase_order_items (id, purchase_order_id, product_id, quantity, unit_cost, created_at) VALUES (?, ?, ?, 4, 2.50, NOW())",
                    id + "-" + i, id, "p-" + i);
    }
}

package com.hung.wms.inventory;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
@WithMockUser(roles = "WAREHOUSE_STAFF")
class InventoryLotDetailTest {
    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private JdbcTemplate jdbc;

    @BeforeEach
    void lots() {
        jdbc.update("INSERT INTO warehouses (id, warehouse_code, name, location, is_deleted, created_at) VALUES ('w-1', 'LOT-W1', 'W', 'HN', FALSE, NOW())");
        for (String id : new String[]{"lot-1", "lot-2"}) {
            jdbc.update("INSERT INTO inventory (id, warehouse_id, product_id, lot_number, quantity, created_at) VALUES (?, 'w-1', 'p-1', ?, 5, NOW())",
                    id, id.toUpperCase());
            jdbc.update("INSERT INTO stock_movements (id, warehouse_id, product_id, inventory_id, performed_by, movement_type, quantity, reason, created_at) VALUES (?, 'w-1', 'p-1', ?, 'u-1', 'IN', 5, 'Receive', NOW())",
                    "m-" + id, id);
        }
    }

    @Test
    void returnsOneLot() throws Exception {
        mockMvc.perform(get("/api/inventory-lots/lot-1")).andExpect(status().isOk())
                .andExpect(jsonPath("$.lotNumber").value("LOT-1"))
                .andExpect(jsonPath("$.warehouseId").value("w-1"))
                .andExpect(jsonPath("$.quantity").value(5));
    }

    @Test
    void unknownLotIsNotFound() throws Exception {
        mockMvc.perform(get("/api/inventory-lots/missing")).andExpect(status().isNotFound());
    }

    @Test
    void movementsCanBeLimitedToOneLot() throws Exception {
        mockMvc.perform(get("/api/stock-movements").param("lotId", "lot-2")).andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].lotNumber").value("LOT-2"));
    }
}

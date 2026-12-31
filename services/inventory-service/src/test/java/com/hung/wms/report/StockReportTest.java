package com.hung.wms.report;

import java.time.LocalDate;
import java.time.LocalDateTime;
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

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
@WithMockUser(roles = "WAREHOUSE_STAFF")
class StockReportTest {
    private static final LocalDate DAY = LocalDate.of(2026, 12, 20);

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private JdbcTemplate jdbc;

    @BeforeEach
    void stock() {
        for (String id : new String[]{"w-1", "w-2"})
            jdbc.update("INSERT INTO warehouses (id, warehouse_code, name, location, is_deleted, created_at) VALUES (?, ?, ?, 'HN', FALSE, NOW())",
                    id, "SR-" + id, id);
        LocalDate today = LocalDate.now();
        lot("l-1", "w-1", "p-1", "LOT-1", today.minusDays(1), 5);
        lot("l-2", "w-1", "p-1", "LOT-2", today, 7);
        lot("l-3", "w-1", "p-2", "LOT-3", today.plusDays(31), 3);
        lot("l-4", "w-2", "p-1", "=1+1", null, 40);
        movement("m-1", "w-1", "p-1", "l-1", "IN", 5, DAY.atStartOfDay());
        movement("m-2", "w-1", "p-2", "l-3", "IN", 3, DAY.atTime(23, 59, 59));
        movement("m-3", "w-2", "p-1", "l-4", "IN", 40, DAY.plusDays(1).atTime(9, 0));
        movement("m-4", "w-2", "p-1", "l-4", "OUT", 9, DAY.atTime(9, 0));
        movement("m-5", "w-1", "p-1", "l-2", "IN", 7, DAY.plusDays(2).atStartOfDay());
    }

    @Test
    void inboundByDayIncludesBothEndsAndIgnoresOutbound() throws Exception {
        mockMvc.perform(get("/api/reports/inbound").param("from", "2026-12-20").param("to", "2026-12-21"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].key", contains("2026-12-20", "2026-12-21")))
                .andExpect(jsonPath("$[*].totalQuantity", contains(8, 40)))
                .andExpect(jsonPath("$[*].movementCount", contains(2, 1)));
    }

    @Test
    void inboundCanBeRankedByWarehouseOrProduct() throws Exception {
        mockMvc.perform(get("/api/reports/inbound").param("from", "2026-12-20").param("to", "2026-12-22").param("groupBy", "WAREHOUSE"))
                .andExpect(jsonPath("$[*].key", contains("w-2", "w-1")))
                .andExpect(jsonPath("$[*].totalQuantity", contains(40, 15)));
        mockMvc.perform(get("/api/reports/inbound").param("from", "2026-12-20").param("to", "2026-12-22").param("groupBy", "PRODUCT")
                        .param("warehouseId", "w-1").param("productId", ""))
                .andExpect(jsonPath("$[*].key", contains("p-1", "p-2")))
                .andExpect(jsonPath("$[*].totalQuantity", contains(12, 3)));
    }

    @Test
    void rejectsAMissingReversedOrTooLongPeriod() throws Exception {
        mockMvc.perform(get("/api/reports/inbound").param("from", "2026-12-20")).andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/reports/inbound").param("from", "2026-12-20").param("to", "2026-12-19")).andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/reports/inbound").param("from", "2025-01-01").param("to", "2026-01-02")).andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/reports/inbound").param("from", "2025-01-01").param("to", "2026-01-01")).andExpect(status().isOk());
    }

    @Test
    void stockIsSummedPerWarehouse() throws Exception {
        mockMvc.perform(get("/api/reports/stock-summary")).andExpect(status().isOk())
                .andExpect(jsonPath("$[*].warehouseId", contains("w-2", "w-1")))
                .andExpect(jsonPath("$[*].totalQuantity", contains(40, 15)))
                .andExpect(jsonPath("$[*].productCount", contains(1, 2)))
                .andExpect(jsonPath("$[*].lotCount", contains(1, 3)));
        mockMvc.perform(get("/api/reports/stock-summary").param("productId", "p-2"))
                .andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    void everyExpiryGroupIsListedAndALotIsUsableOnItsExpiryDate() throws Exception {
        mockMvc.perform(get("/api/reports/expiry")).andExpect(status().isOk())
                .andExpect(jsonPath("$[*].bucket", contains("EXPIRED", "WITHIN_30_DAYS", "WITHIN_60_DAYS", "WITHIN_90_DAYS", "LATER", "NO_EXPIRY")))
                .andExpect(jsonPath("$[*].totalQuantity", contains(5, 7, 3, 0, 0, 40)));
        mockMvc.perform(get("/api/reports/expiry").param("warehouseId", "w-2"))
                .andExpect(jsonPath("$[*].lotCount", contains(0, 0, 0, 0, 0, 1)));
    }

    @Test
    void movementsCanBeFilteredByDateAndExported() throws Exception {
        mockMvc.perform(get("/api/stock-movements").param("from", "2026-12-20").param("to", "2026-12-20"))
                .andExpect(jsonPath("$.totalElements").value(3));

        String csv = mockMvc.perform(get("/api/stock-movements/export").param("from", "2026-12-20").param("to", "2026-12-21").param("warehouseId", "w-2"))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", "text/csv;charset=UTF-8"))
                .andReturn().getResponse().getContentAsString();
        assertThat(csv.lines()).containsExactly(
                "\uFEFFDate,Warehouse,Product ID,Lot,Expiry date,Quantity,Reason,By",
                "2026-12-21 09:00:00,SR-w-2,p-1,'=1+1,,40,\"Receive, checked\",",
                "2026-12-20 09:00:00,SR-w-2,p-1,'=1+1,,-9,\"Receive, checked\",");
    }

    private void lot(String id, String warehouse, String product, String number, LocalDate expiry, int quantity) {
        jdbc.update("INSERT INTO inventory (id, warehouse_id, product_id, lot_number, expiry_date, quantity, created_at) VALUES (?, ?, ?, ?, ?, ?, NOW())",
                id, warehouse, product, number, expiry, quantity);
    }

    private void movement(String id, String warehouse, String product, String lot, String type, int quantity, LocalDateTime at) {
        jdbc.update("INSERT INTO stock_movements (id, warehouse_id, product_id, inventory_id, performed_by, movement_type, quantity, reason, created_at)"
                + " VALUES (?, ?, ?, ?, 'u-1', ?, ?, 'Receive, checked', ?)", id, warehouse, product, lot, type, quantity, at);
    }
}

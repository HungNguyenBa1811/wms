package com.hung.wms.report;

import com.hung.wms.report.dto.request.DailyInboundReportSearchRequest;
import com.hung.wms.report.dto.response.DailyInboundReportResponse;
import com.hung.wms.report.service.DailyInboundReportService;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.quartz.Scheduler;
import org.quartz.TriggerKey;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class DailyInboundReportTest {
    private static final LocalDate DAY = LocalDate.of(2026, 12, 20);

    @Autowired
    private DailyInboundReportService reports;
    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private Scheduler scheduler;

    @BeforeEach
    void warehouses() {
        for (String id : new String[]{"w-1", "w-2"})
            jdbc.update("INSERT INTO warehouses (id, warehouse_code, name, location, is_deleted, created_at) VALUES (?, ?, ?, ?, FALSE, NOW())",
                    id, "REPORT-" + id, id, "HN");
    }

    @Test
    void sumsOnlyInboundMovementsOfThatDayPerWarehouseAndProduct() {
        movement("w-1", "p-1", "IN", 5, DAY.atStartOfDay());
        movement("w-1", "p-1", "IN", 7, DAY.atTime(23, 59, 59));
        movement("w-1", "p-2", "IN", 3, DAY.atTime(12, 0));
        movement("w-2", "p-1", "IN", 4, DAY.atTime(12, 0));
        movement("w-1", "p-1", "OUT", 100, DAY.atTime(12, 0));
        movement("w-1", "p-1", "IN", 100, DAY.minusDays(1).atTime(23, 59, 59));
        movement("w-1", "p-1", "IN", 100, DAY.plusDays(1).atStartOfDay());

        assertThat(reports.generate(DAY))
                .extracting(DailyInboundReportResponse::getWarehouseId, DailyInboundReportResponse::getProductId,
                        DailyInboundReportResponse::getTotalQuantity, DailyInboundReportResponse::getMovementCount)
                .containsExactlyInAnyOrder(tuple("w-1", "p-1", 12L, 2L), tuple("w-1", "p-2", 3L, 1L), tuple("w-2", "p-1", 4L, 1L));
    }

    @Test
    void runningAgainReplacesThatDayAndKeepsOtherDays() {
        movement("w-1", "p-1", "IN", 5, DAY.atTime(9, 0));
        movement("w-1", "p-1", "IN", 2, DAY.minusDays(1).atTime(9, 0));
        reports.generate(DAY.minusDays(1));
        reports.generate(DAY);
        movement("w-1", "p-1", "IN", 6, DAY.atTime(10, 0));
        reports.generate(DAY);

        DailyInboundReportSearchRequest search = new DailyInboundReportSearchRequest();
        search.setWarehouseId("w-1");
        assertThat(reports.findAllReports(search, PageRequest.of(0, 10)).getContent())
                .extracting(DailyInboundReportResponse::getReportDate, DailyInboundReportResponse::getTotalQuantity)
                .containsExactlyInAnyOrder(tuple(DAY, 11L), tuple(DAY.minusDays(1), 2L));
        search.setFrom(DAY);
        assertThat(reports.findAllReports(search, PageRequest.of(0, 10)).getContent())
                .extracting(DailyInboundReportResponse::getReportDate).containsExactly(DAY);
        search.setFrom(null);
        search.setTo(DAY.minusDays(1));
        assertThat(reports.findAllReports(search, PageRequest.of(0, 10)).getContent())
                .extracting(DailyInboundReportResponse::getReportDate).containsExactly(DAY.minusDays(1));
    }

    @Test
    void schedulerRunsTheJobAtOneInTheMorning() throws Exception {
        LocalDateTime next = scheduler.getTrigger(TriggerKey.triggerKey("daily-inbound-report")).getNextFireTime()
                .toInstant().atZone(ZoneId.systemDefault()).toLocalDateTime();
        assertThat(next.toLocalTime()).isEqualTo("01:00");
    }

    private void movement(String warehouse, String product, String type, int quantity, LocalDateTime at) {
        String lot = UUID.randomUUID().toString();
        jdbc.update("INSERT INTO inventory (id, warehouse_id, product_id, lot_number, quantity, created_at) VALUES (?, ?, ?, ?, ?, ?)",
                lot, warehouse, product, lot, quantity, at);
        jdbc.update("INSERT INTO stock_movements (id, product_id, warehouse_id, inventory_id, performed_by, movement_type, quantity, reason, created_at)"
                        + " VALUES (?, ?, ?, ?, 'user-1', ?, ?, 'test', ?)",
                UUID.randomUUID().toString(), product, warehouse, lot, type, quantity, at);
    }
}

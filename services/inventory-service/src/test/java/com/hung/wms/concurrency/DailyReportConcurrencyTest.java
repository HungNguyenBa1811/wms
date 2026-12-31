package com.hung.wms.concurrency;

import com.hung.wms.common.exception.InvalidStateException;
import com.hung.wms.report.service.DailyInboundReportService;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.RepeatedTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Tạo báo cáo cùng ngày song song")
class DailyReportConcurrencyTest extends ConcurrencyTestSupport {
    private static final LocalDate DAY = LocalDate.of(2020, 1, 15);

    @Autowired
    private DailyInboundReportService reports;
    @Autowired
    private JdbcTemplate jdbc;

    @RepeatedTest(5)
    @DisplayName("không cộng trùng, request thua nhận 409 thay vì 500")
    void losersGetAConflict() {
        jdbc.update("DELETE FROM daily_inbound_reports WHERE report_date = ?", DAY);
        String warehouse = newWarehouse().getId();
        String lot = UUID.randomUUID().toString();
        jdbc.update("INSERT INTO inventory (id, warehouse_id, product_id, lot_number, quantity, created_at) VALUES (?, ?, 'p-1', ?, 5, NOW())",
                lot, warehouse, lot);
        jdbc.update("INSERT INTO stock_movements (id, product_id, warehouse_id, inventory_id, performed_by, movement_type, quantity, reason, created_at)"
                + " VALUES (?, 'p-1', ?, ?, 'user-1', 'IN', 5, 'test', ?)", UUID.randomUUID().toString(), warehouse, lot, DAY.atTime(9, 0));

        List<Throwable> results = outcomes(runTogether(4, () -> reports.generate(DAY)));

        assertThat(successCount(results)).isPositive();
        assertThat(results).allSatisfy(result -> {
            if (result != null) assertThat(result).isInstanceOf(InvalidStateException.class);
        });
        assertThat(jdbc.queryForList("SELECT total_quantity FROM daily_inbound_reports WHERE report_date = ? AND warehouse_id = ?",
                Long.class, DAY, warehouse)).containsExactly(5L);
    }
}

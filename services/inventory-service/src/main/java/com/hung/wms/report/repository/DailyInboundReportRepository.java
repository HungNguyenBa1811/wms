package com.hung.wms.report.repository;

import com.hung.wms.common.repository.BaseRepository;
import com.hung.wms.report.entity.DailyInboundReportEntity;
import java.time.LocalDate;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface DailyInboundReportRepository extends BaseRepository<DailyInboundReportEntity, String> {
    // Bulk delete: deleting entities would be flushed after the INSERTs and break the unique key
    @Modifying
    @Query("DELETE FROM DailyInboundReportEntity r WHERE r.reportDate = :date")
    void deleteByReportDate(@Param("date") LocalDate date);
}

package com.hung.wms.report.job;

import com.hung.wms.report.service.DailyInboundReportService;
import java.time.LocalDate;
import java.time.ZoneId;
import lombok.extern.slf4j.Slf4j;
import org.quartz.DisallowConcurrentExecution;
import org.quartz.JobExecutionContext;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.quartz.QuartzJobBean;

@Slf4j
@DisallowConcurrentExecution
public class DailyInboundReportJob extends QuartzJobBean {
    @Autowired
    private DailyInboundReportService reportService;

    @Override
    protected void executeInternal(JobExecutionContext context) {
        // The planned time, not now(): a late run still reports the intended day
        LocalDate date = context.getScheduledFireTime().toInstant()
                .atZone(ZoneId.systemDefault()).toLocalDate().minusDays(1);
        int rows = reportService.generate(date).size();
        log.info("Daily inbound report for {}: {} rows", date, rows);
    }
}

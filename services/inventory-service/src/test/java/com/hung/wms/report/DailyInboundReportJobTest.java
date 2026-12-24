package com.hung.wms.report;

import com.hung.wms.report.job.DailyInboundReportJob;
import com.hung.wms.report.service.DailyInboundReportService;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Date;
import org.junit.jupiter.api.Test;
import org.quartz.JobExecutionContext;
import org.springframework.test.util.ReflectionTestUtils;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class DailyInboundReportJobTest {
    @Test
    void reportsTheDayBeforeThePlannedRunEvenWhenItStartsLate() {
        DailyInboundReportService service = mock(DailyInboundReportService.class);
        DailyInboundReportJob job = new DailyInboundReportJob();
        ReflectionTestUtils.setField(job, "reportService", service);
        JobExecutionContext context = mock(JobExecutionContext.class);
        when(context.getScheduledFireTime()).thenReturn(Date.from(
                LocalDateTime.of(2026, 12, 20, 1, 0).atZone(ZoneId.systemDefault()).toInstant()));

        ReflectionTestUtils.invokeMethod(job, "executeInternal", context);

        verify(service).generate(LocalDate.of(2026, 12, 19));
    }
}

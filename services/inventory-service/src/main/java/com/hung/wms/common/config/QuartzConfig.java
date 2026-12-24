package com.hung.wms.common.config;

import com.hung.wms.report.job.DailyInboundReportJob;
import org.quartz.CronScheduleBuilder;
import org.quartz.JobBuilder;
import org.quartz.JobDetail;
import org.quartz.Trigger;
import org.quartz.TriggerBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class QuartzConfig {
    @Bean
    public JobDetail dailyInboundReportJob() {
        return JobBuilder.newJob(DailyInboundReportJob.class)
                .withIdentity("daily-inbound-report")
                .storeDurably()
                .build();
    }

    @Bean
    public Trigger dailyInboundReportTrigger(JobDetail dailyInboundReportJob, ReportProperties properties) {
        return TriggerBuilder.newTrigger()
                .forJob(dailyInboundReportJob)
                .withIdentity("daily-inbound-report")
                .withSchedule(CronScheduleBuilder.cronSchedule(properties.dailyInboundCron()))
                .build();
    }
}

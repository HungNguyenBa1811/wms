package com.hung.wms.common.config;

import com.hung.wms.purchaseorder.job.ReceiptRetryJob;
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
    public JobDetail receiptRetryJob() {
        return JobBuilder.newJob(ReceiptRetryJob.class)
                .withIdentity("receipt-retry")
                .storeDurably()
                .build();
    }

    // A missed scan needs no catch-up: the next one finds the same orders
    @Bean
    public Trigger receiptRetryTrigger(JobDetail receiptRetryJob, ReceiptRetryProperties properties) {
        return TriggerBuilder.newTrigger()
                .forJob(receiptRetryJob)
                .withIdentity("receipt-retry")
                .withSchedule(CronScheduleBuilder.cronSchedule(properties.scanCron())
                        .withMisfireHandlingInstructionDoNothing())
                .build();
    }
}

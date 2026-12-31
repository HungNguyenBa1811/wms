package com.hung.wms.common.messaging.config;

import com.hung.wms.common.messaging.job.MessageCleanupJob;
import com.hung.wms.common.messaging.job.OutboxJob;
import org.quartz.CronScheduleBuilder;
import org.quartz.Job;
import org.quartz.JobBuilder;
import org.quartz.JobDetail;
import org.quartz.Trigger;
import org.quartz.TriggerBuilder;
import org.springframework.amqp.core.Declarables;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(MessagingProperties.class)
public class MessagingConfig {
    @Bean
    public Declarables messageExchanges() {
        return MessageQueues.exchanges();
    }

    @Bean
    public JobDetail outboxJob() {
        return job(OutboxJob.class, "outbox");
    }

    @Bean
    public Trigger outboxTrigger(JobDetail outboxJob, MessagingProperties properties) {
        return trigger(outboxJob, properties.scanCron());
    }

    @Bean
    public JobDetail messageCleanupJob() {
        return job(MessageCleanupJob.class, "message-cleanup");
    }

    @Bean
    public Trigger messageCleanupTrigger(JobDetail messageCleanupJob, MessagingProperties properties) {
        return trigger(messageCleanupJob, properties.cleanupCron());
    }

    private static JobDetail job(Class<? extends Job> type, String name) {
        return JobBuilder.newJob(type).withIdentity(name).storeDurably().build();
    }

    // A missed run needs no catch-up: the next one finds the same rows
    private static Trigger trigger(JobDetail job, String cron) {
        return TriggerBuilder.newTrigger()
                .forJob(job)
                .withIdentity(job.getKey().getName())
                .withSchedule(CronScheduleBuilder.cronSchedule(cron).withMisfireHandlingInstructionDoNothing())
                .build();
    }
}

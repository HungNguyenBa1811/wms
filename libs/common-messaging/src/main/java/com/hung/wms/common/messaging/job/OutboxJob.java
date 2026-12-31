package com.hung.wms.common.messaging.job;

import com.hung.wms.common.messaging.service.OutboxService;
import org.quartz.DisallowConcurrentExecution;
import org.quartz.JobExecutionContext;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.quartz.QuartzJobBean;

@DisallowConcurrentExecution
public class OutboxJob extends QuartzJobBean {
    @Autowired
    private OutboxService outbox;

    @Override
    protected void executeInternal(JobExecutionContext context) {
        outbox.sendDue();
    }
}

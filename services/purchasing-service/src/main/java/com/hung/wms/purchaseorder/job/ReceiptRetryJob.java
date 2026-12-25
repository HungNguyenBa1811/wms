package com.hung.wms.purchaseorder.job;

import com.hung.wms.purchaseorder.service.PurchaseOrderService;
import org.quartz.DisallowConcurrentExecution;
import org.quartz.JobExecutionContext;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.quartz.QuartzJobBean;

@DisallowConcurrentExecution
public class ReceiptRetryJob extends QuartzJobBean {
    @Autowired
    private PurchaseOrderService purchaseOrderService;

    @Override
    protected void executeInternal(JobExecutionContext context) {
        purchaseOrderService.retryDueReceipts();
    }
}

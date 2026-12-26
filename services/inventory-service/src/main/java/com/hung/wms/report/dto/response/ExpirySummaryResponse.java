package com.hung.wms.report.dto.response;

import com.hung.wms.report.enums.ExpiryBucket;

public record ExpirySummaryResponse(ExpiryBucket bucket, long totalQuantity, long lotCount) {}

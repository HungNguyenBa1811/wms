package com.hung.wms.common.config;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties("wms.receipt-retry")
public record ReceiptRetryProperties(@NotBlank String scanCron, @NotNull Duration firstDelay, @Min(1) int maxAttempts) {}

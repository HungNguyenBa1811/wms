package com.hung.wms.common.config;

import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties("wms.report")
public record ReportProperties(@NotBlank String dailyInboundCron) {}

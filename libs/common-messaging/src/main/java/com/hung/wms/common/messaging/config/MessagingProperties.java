package com.hung.wms.common.messaging.config;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties("wms.messaging")
public record MessagingProperties(@NotBlank String scanCron, @NotBlank String cleanupCron, @NotNull Duration keep) {}

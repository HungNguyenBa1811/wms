package com.hung.wms.common.config;

import jakarta.validation.constraints.NotNull;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties("wms.receipt")
public record ReceiptProperties(@NotNull Duration answerTimeout) {}

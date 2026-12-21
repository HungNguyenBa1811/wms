package com.hung.wms.common.config;

import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties("wms")
public record ReceiptProperties(@NotBlank String receiptKey) {
    @Override
    public String toString() {
        return "ReceiptProperties[receiptKey=***]";
    }
}

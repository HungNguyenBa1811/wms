package com.hung.wms.common.config;

import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties("jwt")
public record JwtProperties(@NotBlank String secret) {
    @Override
    public String toString() {
        return "JwtProperties[secret=***]";
    }
}

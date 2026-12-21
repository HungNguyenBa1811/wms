package com.hung.wms.common.config;

import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties("wms.services")
public record CatalogClientProperties(@NotBlank String purchasingUrl, @NotBlank String inventoryUrl) {}

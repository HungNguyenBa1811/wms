package com.hung.wms.common.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties({JwtProperties.class, InventoryClientProperties.class, ReceiptProperties.class,
        ReportProperties.class})
public class PropertiesConfig {}

package com.hung.wms.common.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties({JwtProperties.class, PurchasingClientProperties.class, ReceiptProperties.class,
        ReceiptRetryProperties.class})
public class PropertiesConfig {}

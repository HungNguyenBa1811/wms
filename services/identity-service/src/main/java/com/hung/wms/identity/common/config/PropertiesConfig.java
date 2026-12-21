package com.hung.wms.identity.common.config;

import com.hung.wms.common.config.JwtProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties({JwtProperties.class, JwtIssuerProperties.class})
public class PropertiesConfig {}

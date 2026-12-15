package com.hung.wms.gateway;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

// Scans only com.hung.wms.gateway: from common-web it takes just the JWT pieces it needs
// (GatewaySecurityConfig @Import), not GlobalExceptionHandler or the JPA auditor
@SpringBootApplication
public class ApiGatewayApplication {
    public static void main(String[] args) {
        SpringApplication.run(ApiGatewayApplication.class, args);
    }
}

package com.hung.wms.identity;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

// com.hung.wms.common = libs/common-web (GlobalExceptionHandler, JWT filter, SecurityErrorHandler, auditor).
// JPA entities / repositories are still only looked up under com.hung.wms.identity (the package of this class).
@SpringBootApplication(scanBasePackages = {"com.hung.wms.identity", "com.hung.wms.common"})
public class IdentityServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(IdentityServiceApplication.class, args);
    }
}

package com.hung.wms.identity;

import com.hung.wms.identity.common.config.JwtIssuerProperties;
import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
class IdentityServiceApplicationTests {
    @Test
    void bindsTokenLifetimeFromTestProfile(@Autowired JwtIssuerProperties issuer) {
        assertThat(issuer.expiration()).isEqualTo(Duration.ofHours(1));
    }
}

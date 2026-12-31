package com.hung.wms.identity.web;

import com.hung.wms.common.config.LocaleConfig;
import com.hung.wms.common.exception.handler.SecurityErrorHandler;
import com.hung.wms.common.security.service.JwtService;
import com.hung.wms.identity.common.config.WebSecurityConfig;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultMatcher;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Base for the @WebMvcTest slices of identity-service. Uses the real security chain (WebSecurityConfig +
 * SecurityErrorHandler from common-web). JwtAuthenticationFilter is picked up by the slice (it is a Filter),
 * its JwtService is mocked.
 */
@Import({WebSecurityConfig.class, SecurityErrorHandler.class, LocaleConfig.class})
public abstract class ControllerSliceTestSupport {
    @Autowired
    protected MockMvc mockMvc;

    @MockitoBean
    protected JwtService jwtService;

    @MockitoBean
    protected UserDetailsService userDetailsService;

    /** Status + every field of ErrorResponse (timestamp, status, error, message, path, detail). */
    protected static ResultMatcher errorResponse(int status, String message, String path) {
        return result -> {
            status().is(status).match(result);
            jsonPath("$.timestamp").exists().match(result);
            jsonPath("$.status").value(status).match(result);
            jsonPath("$.error").value(HttpStatus.valueOf(status).getReasonPhrase()).match(result);
            jsonPath("$.message").value(message).match(result);
            jsonPath("$.path").value(path).match(result);
            jsonPath("$.detail").isArray().match(result);
        };
    }
}

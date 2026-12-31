package com.hung.wms.common.config;

import com.hung.wms.common.exception.handler.SecurityErrorHandler;
import com.hung.wms.common.security.JwtAuthenticationFilter;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableWebSecurity
public class WebSecurityConfig {
    private static final String[] SUPPLIERS = {
            "/api/suppliers/**"
    };

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http,
                                                   JwtAuthenticationFilter jwtAuthenticationFilter,
                                                   SecurityErrorHandler securityErrorHandler) throws Exception {
        http
                .csrf(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/error").permitAll()
                        .requestMatchers("/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html").permitAll()
                        .requestMatchers("/internal/**").hasAnyRole("ADMIN", "MANAGER")
                        .requestMatchers(HttpMethod.POST, "/api/purchase-orders/*/receive/reconcile")
                            .hasAnyRole("ADMIN", "MANAGER")
                        .requestMatchers(HttpMethod.POST, "/api/purchase-orders/*/receive", "/api/purchase-orders/*/receive/retry")
                            .hasAnyRole("ADMIN", "MANAGER", "WAREHOUSE_STAFF")
                        .requestMatchers(HttpMethod.POST, "/api/purchase-orders", "/api/purchase-orders/*/items")
                            .hasAnyRole("ADMIN", "MANAGER", "PURCHASING_STAFF")
                        .requestMatchers(HttpMethod.POST, SUPPLIERS).hasAnyRole("ADMIN", "MANAGER", "PURCHASING_STAFF")
                        .requestMatchers(HttpMethod.PUT, SUPPLIERS).hasAnyRole("ADMIN", "MANAGER", "PURCHASING_STAFF")
                        .requestMatchers(HttpMethod.DELETE, SUPPLIERS).hasAnyRole("ADMIN", "MANAGER")
                        .requestMatchers(HttpMethod.GET, "/**").hasAnyRole("ADMIN", "MANAGER", "PURCHASING_STAFF", "WAREHOUSE_STAFF")
                        .anyRequest().hasRole("ADMIN")
                )
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint(securityErrorHandler)
                        .accessDeniedHandler(securityErrorHandler))
                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }

    // Run the JWT filter in the security chain only, not in the servlet container too
    @Bean
    public FilterRegistrationBean<JwtAuthenticationFilter> jwtAuthenticationFilterRegistration(JwtAuthenticationFilter filter) {
        FilterRegistrationBean<JwtAuthenticationFilter> registration = new FilterRegistrationBean<>(filter);
        registration.setEnabled(false);
        return registration;
    }
}

package com.hung.wms.common.config;

import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Locale;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.web.servlet.i18n.AcceptHeaderLocaleResolver;
import org.springframework.web.servlet.LocaleResolver;

@Configuration
public class LocaleConfig {
    @Bean
    public LocaleResolver localeResolver() {
        AcceptHeaderLocaleResolver resolver = new AcceptHeaderLocaleResolver() {
            // For "*" the servlet container would answer with the language of the server machine
            @Override
            public Locale resolveLocale(HttpServletRequest request) {
                return "*".equals(request.getHeader(HttpHeaders.ACCEPT_LANGUAGE))
                        ? Locale.ENGLISH
                        : super.resolveLocale(request);
            }
        };
        resolver.setSupportedLocales(List.of(Locale.ENGLISH, Locale.forLanguageTag("vi")));
        resolver.setDefaultLocale(Locale.ENGLISH);
        return resolver;
    }
}

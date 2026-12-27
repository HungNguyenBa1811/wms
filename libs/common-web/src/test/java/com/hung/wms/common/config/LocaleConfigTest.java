package com.hung.wms.common.config;

import java.util.Collections;
import java.util.Enumeration;
import java.util.List;
import java.util.Locale;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.servlet.LocaleResolver;

import static org.assertj.core.api.Assertions.assertThat;

class LocaleConfigTest {
    private final LocaleResolver resolver = new LocaleConfig().localeResolver();

    @ParameterizedTest
    @CsvSource(delimiter = '|', nullValues = "none", value = {
            "vi | vi", "vi-VN,vi;q=0.9,en;q=0.8 | vi", "en-US,en;q=0.9,vi;q=0.8 | en", "fr,vi;q=0.5 | vi", "fr | en"})
    @DisplayName("chọn ngôn ngữ được hỗ trợ theo thứ tự ưu tiên trong Accept-Language")
    void picksASupportedLanguage(String header, String expected) {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Accept-Language", header);
        assertThat(resolver.resolveLocale(request)).isEqualTo(Locale.forLanguageTag(expected));
    }

    @ParameterizedTest
    @CsvSource(nullValues = "none", value = {"none", "*"})
    @DisplayName("không nêu ngôn ngữ -> tiếng Anh, kể cả khi máy chủ dùng tiếng Việt")
    void ignoresTheLanguageOfTheServer(String header) {
        // Tomcat answers with the JVM locale when the header names no language
        MockHttpServletRequest request = new MockHttpServletRequest() {
            @Override
            public Locale getLocale() {
                return Locale.forLanguageTag("vi-VN");
            }

            @Override
            public Enumeration<Locale> getLocales() {
                return Collections.enumeration(List.of(getLocale()));
            }
        };
        if (header != null) request.addHeader("Accept-Language", header);
        assertThat(resolver.resolveLocale(request)).isEqualTo(Locale.ENGLISH);
    }
}

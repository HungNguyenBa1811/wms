package com.hung.wms.common.config;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.TreeMap;
import java.util.regex.MatchResult;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

class MessageFilesTest {
    private static final Pattern PLACEHOLDER = Pattern.compile("\\{\\w+}");

    @ParameterizedTest
    @ValueSource(strings = {
            "libs/common-web/src/main/resources/i18n/common",
            "api-gateway/src/main/resources/i18n/messages",
            "services/catalog-service/src/main/resources/i18n/messages",
            "services/identity-service/src/main/resources/i18n/messages",
            "services/inventory-service/src/main/resources/i18n/messages",
            "services/purchasing-service/src/main/resources/i18n/messages"})
    @DisplayName("bản tiếng Việt có đủ key và đúng các tham số của bản tiếng Anh")
    void vietnameseMatchesEnglish(String file) throws IOException {
        assertThat(placeholders(file + "_vi.properties")).isEqualTo(placeholders(file + ".properties"));
    }

    private static Map<String, List<String>> placeholders(String file) throws IOException {
        Properties messages = new Properties();
        try (Reader reader = Files.newBufferedReader(Path.of("../..", file))) {
            messages.load(reader);
        }
        Map<String, List<String>> result = new TreeMap<>();
        for (String key : messages.stringPropertyNames()) {
            Stream<String> names = PLACEHOLDER.matcher(messages.getProperty(key)).results().map(MatchResult::group);
            result.put(key, names.distinct().sorted().toList());
        }
        return result;
    }
}

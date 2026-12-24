package com.hung.wms.common.repository.specification;

// No lower(): the column collation already ignores case, and lower() would skip the index
final class LikePattern {
    static final char ESCAPE = '!';

    private LikePattern() {
    }

    static String contains(String value) {
        return "%" + escape(value.trim()) + "%";
    }

    static String startsWith(String value) {
        return escape(value.trim()) + "%";
    }

    private static String escape(String value) {
        return value
                .replace(String.valueOf(ESCAPE), "" + ESCAPE + ESCAPE)
                .replace("%", ESCAPE + "%")
                .replace("_", ESCAPE + "_");
    }
}

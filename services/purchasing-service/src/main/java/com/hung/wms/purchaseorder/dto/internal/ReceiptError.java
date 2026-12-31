package com.hung.wms.purchaseorder.dto.internal;

import java.util.List;
import tools.jackson.databind.json.JsonMapper;

/** Why the last receipt failed, saved as a message key so that each reader gets it in their own language. */
public record ReceiptError(String key, List<Object> args) {
    private static final JsonMapper JSON = JsonMapper.builder().build();

    public static ReceiptError of(String key, Object... args) {
        return new ReceiptError(key, List.of(args));
    }

    public static ReceiptError fromJson(String json) {
        return JSON.readValue(json, ReceiptError.class);
    }

    public String toJson() {
        return JSON.writeValueAsString(this);
    }
}

package com.hung.wms.purchaseorder.dto.internal;

import com.hung.wms.common.exception.AppException;
import java.util.Arrays;
import java.util.List;
import tools.jackson.databind.json.JsonMapper;

/** Why the last delivery failed, saved as a message key so that each reader gets it in their own language. */
public record ReceiptError(String key, List<Object> args) {
    private static final JsonMapper JSON = JsonMapper.builder().build();

    public static ReceiptError of(RuntimeException failure) {
        return failure instanceof AppException app
                ? new ReceiptError(app.getMessageKey(), Arrays.asList(app.getArgs()))
                : new ReceiptError("receipt.unexpectedError", List.of());
    }

    public static ReceiptError fromJson(String json) {
        return JSON.readValue(json, ReceiptError.class);
    }

    public String toJson() {
        return JSON.writeValueAsString(this);
    }
}

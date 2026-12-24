package com.hung.wms.common.exception;

public class LotExpiryMismatchException extends InvalidStateException {
    public static final String CODE = "LOT_EXPIRY_MISMATCH";

    public LotExpiryMismatchException(String message, Object data) {
        super(message, data);
    }

    @Override
    public String getCode() {
        return CODE;
    }
}

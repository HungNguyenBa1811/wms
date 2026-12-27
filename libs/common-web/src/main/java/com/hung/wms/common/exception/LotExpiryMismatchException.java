package com.hung.wms.common.exception;

public class LotExpiryMismatchException extends InvalidStateException {
    public static final String CODE = "LOT_EXPIRY_MISMATCH";

    public LotExpiryMismatchException(Object lotNumber, Object productId, Object data) {
        super("lot.expiryMismatch", data, lotNumber, productId);
    }

    @Override
    public String getCode() {
        return CODE;
    }
}

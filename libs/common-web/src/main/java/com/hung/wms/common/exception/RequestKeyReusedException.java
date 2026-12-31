package com.hung.wms.common.exception;

public class RequestKeyReusedException extends InvalidStateException {
    public static final String CODE = "REQUEST_KEY_REUSED";

    public RequestKeyReusedException() {
        super("request.keyReused");
    }

    @Override
    public String getCode() {
        return CODE;
    }
}

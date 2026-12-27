package com.hung.wms.common.exception;

import org.springframework.http.HttpStatus;

public class InvalidStateException extends AppException {
    public InvalidStateException(String messageKey) {
        this(messageKey, null);
    }

    public InvalidStateException(String messageKey, Object data, Object... args) {
        super(HttpStatus.CONFLICT, messageKey, data, args);
    }
}

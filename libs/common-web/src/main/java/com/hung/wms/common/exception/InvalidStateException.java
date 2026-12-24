package com.hung.wms.common.exception;

import org.springframework.http.HttpStatus;

public class InvalidStateException extends AppException {
    public InvalidStateException(String message) {
        super(HttpStatus.CONFLICT, message);
    }

    public InvalidStateException(String message, Object data) {
        super(HttpStatus.CONFLICT, message, data);
    }
}

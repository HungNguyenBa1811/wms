package com.hung.wms.common.exception;

import org.springframework.http.HttpStatus;

public class ResourceInUseException extends AppException {
    public ResourceInUseException(String messageKey, Object... args) {
        super(HttpStatus.CONFLICT, messageKey, args);
    }
}

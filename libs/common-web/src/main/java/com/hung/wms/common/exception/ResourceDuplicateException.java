package com.hung.wms.common.exception;

import org.springframework.http.HttpStatus;

public class ResourceDuplicateException extends AppException {
    public ResourceDuplicateException(String message) {
        super(HttpStatus.CONFLICT, message);
    }
}

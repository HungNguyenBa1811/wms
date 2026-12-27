package com.hung.wms.common.exception;

import java.util.Arrays;
import lombok.Getter;
import org.springframework.http.HttpStatus;

/** Carries a key of the i18n message files. GlobalExceptionHandler turns it into the language of the request. */
@Getter
public class AppException extends RuntimeException {
    private final HttpStatus status;
    private final String messageKey;
    private final transient Object[] args;
    private final transient Object data;

    public AppException(HttpStatus status, String messageKey, Object... args) {
        this(status, messageKey, null, args);
    }

    protected AppException(HttpStatus status, String messageKey, Object data, Object[] args) {
        super(args.length == 0 ? messageKey : messageKey + " " + Arrays.toString(args));
        this.status = status;
        this.messageKey = messageKey;
        this.args = args;
        this.data = data;
    }

    public String getCode() {
        return null;
    }
}

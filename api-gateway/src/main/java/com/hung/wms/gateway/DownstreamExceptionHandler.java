package com.hung.wms.gateway;

import com.hung.wms.common.dto.response.ErrorResponse;
import jakarta.servlet.http.HttpServletRequest;
import java.io.UncheckedIOException;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.client.ResourceAccessException;

@RestControllerAdvice
public class DownstreamExceptionHandler {
    @ExceptionHandler({ResourceAccessException.class, UncheckedIOException.class})
    @ResponseStatus(HttpStatus.SERVICE_UNAVAILABLE)
    public ErrorResponse unavailable(HttpServletRequest request) {
        ErrorResponse error = new ErrorResponse();
        error.setStatus(503);
        error.setError(HttpStatus.SERVICE_UNAVAILABLE.getReasonPhrase());
        error.setPath(request.getRequestURI());
        error.setMessage("Downstream service is unavailable");
        return error;
    }
}

package com.hung.wms.gateway.exception;

import com.hung.wms.common.dto.response.ErrorResponse;
import jakarta.servlet.http.HttpServletRequest;
import java.io.UncheckedIOException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.context.MessageSource;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;

@RestControllerAdvice
public class DownstreamExceptionHandler {
    @Autowired
    private MessageSource messageSource;

    // The load balancer throws HttpServerErrorException when Eureka has no instance of the service
    @ExceptionHandler({ResourceAccessException.class, UncheckedIOException.class, HttpServerErrorException.class})
    @ResponseStatus(HttpStatus.SERVICE_UNAVAILABLE)
    public ErrorResponse unavailable(HttpServletRequest request) {
        String message = messageSource.getMessage("gateway.downstreamUnavailable", null, LocaleContextHolder.getLocale());
        return ErrorResponse.of(HttpStatus.SERVICE_UNAVAILABLE, message, request.getRequestURI());
    }
}

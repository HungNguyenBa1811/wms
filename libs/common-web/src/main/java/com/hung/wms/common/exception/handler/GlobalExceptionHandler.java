package com.hung.wms.common.exception.handler;

import com.hung.wms.common.dto.response.ErrorResponse;
import com.hung.wms.common.exception.AppException;
import java.util.ArrayList;
import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.data.core.PropertyReferenceException;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.validation.FieldError;
import org.springframework.validation.ObjectError;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.exc.InvalidFormatException;
import tools.jackson.databind.exc.MismatchedInputException;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {
    @ExceptionHandler(AppException.class)
    public ResponseEntity<Object> handleAppException(AppException ex, WebRequest request) {
        ErrorResponse errorResponse = buildErrorResponse(ex.getStatus(), translate(ex.getMessageKey(), ex.getArgs()), request);
        errorResponse.setCode(ex.getCode());
        errorResponse.setData(ex.getData());
        return new ResponseEntity<>(errorResponse, ex.getStatus());
    }

    // Without this, @PreAuthorize denials would end in Exception.class and return 500
    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<Object> handleAccessDeniedException(AccessDeniedException ex, WebRequest request) {
        return buildResponse(HttpStatus.FORBIDDEN, translate("error.forbidden"), request);
    }

    @ExceptionHandler(PropertyReferenceException.class)
    public ResponseEntity<Object> handlePropertyReferenceException(
            PropertyReferenceException ex, WebRequest request
    ) {
        return buildResponse(HttpStatus.BAD_REQUEST, translate("error.sortField", ex.getPropertyName()), request);
    }

    @ExceptionHandler(BadCredentialsException.class)
    public ResponseEntity<Object> handleBadCredentialsException(
        BadCredentialsException ex,
        WebRequest request
    ) {
        return buildResponse(HttpStatus.UNAUTHORIZED, translate("error.badCredentials"), request);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Object> handleUnexpectedException(Exception ex, WebRequest request) {
        log.error("Unhandled exception", ex);
        return buildResponse(HttpStatus.INTERNAL_SERVER_ERROR, translate("error.internal"), request);
    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException ex,
            HttpHeaders headers,
            HttpStatusCode status,
            WebRequest request
    ) {
        List<String> detail = new ArrayList<>();
        for (FieldError error : ex.getBindingResult().getFieldErrors()) {
            if (error.isBindingFailure())
                detail.add(error.getField() + ": " + invalidValue(error.getRejectedValue()));
            else
                detail.add(error.getField() + ": " + error.getDefaultMessage());
        }
        for (ObjectError error : ex.getBindingResult().getGlobalErrors()) {
            detail.add(error.getDefaultMessage());
        }
        ErrorResponse error = buildErrorResponse(HttpStatus.BAD_REQUEST, translate("error.validation"), request);
        error.setDetail(detail);
        return ResponseEntity.badRequest().body(error);
    }

    @Override
    protected ResponseEntity<Object> handleHttpMessageNotReadable(
            HttpMessageNotReadableException ex,
            HttpHeaders headers,
            HttpStatusCode status,
            WebRequest request
    ) {
        List<String> detail = new ArrayList<>();
        if (ex.getCause() instanceof MismatchedInputException mismatch && !mismatch.getPath().isEmpty()) {
            String field = toFieldPath(mismatch.getPath());
            if (mismatch instanceof InvalidFormatException invalidFormat)
                detail.add(field + ": " + invalidValue(invalidFormat.getValue()));
            else
                detail.add(field + ": " + translate("error.invalidType"));
        }
        ErrorResponse error = buildErrorResponse(HttpStatus.BAD_REQUEST, translate("error.malformedBody"), request);
        error.setDetail(detail);
        return ResponseEntity.badRequest().body(error);
    }

    @Override
    protected ResponseEntity<Object> handleExceptionInternal(
            Exception ex,
            Object body,
            HttpHeaders headers,
            HttpStatusCode statusCode,
            WebRequest request
    ) {
        ResponseEntity<Object> response = super.handleExceptionInternal(ex, body, headers, statusCode, request);
        if (response == null || !(response.getBody() instanceof ProblemDetail problemDetail))
            return response;
        HttpStatus status = HttpStatus.valueOf(response.getStatusCode().value());
        String message = problemDetail.getDetail() != null ? problemDetail.getDetail() : status.getReasonPhrase();
        return new ResponseEntity<>(buildErrorResponse(status, message, request), response.getHeaders(), status);
    }

    private String translate(String key, Object... args) {
        return getMessageSource().getMessage(key, args, key, LocaleContextHolder.getLocale());
    }

    // As text, so that a rejected number keeps its digits
    private String invalidValue(Object value) {
        return translate("error.invalidValue", String.valueOf(value));
    }

    private String toFieldPath(List<JacksonException.Reference> path) {
        StringBuilder field = new StringBuilder();
        for (JacksonException.Reference reference : path) {
            if (reference.getPropertyName() != null) {
                if (!field.isEmpty())
                    field.append('.');
                field.append(reference.getPropertyName());
            } else if (reference.getIndex() >= 0) {
                field.append('[').append(reference.getIndex()).append(']');
            }
        }
        return field.toString();
    }

    private ResponseEntity<Object> buildResponse(HttpStatus status, String message, WebRequest request) {
        return new ResponseEntity<>(buildErrorResponse(status, message, request), status);
    }

    private ErrorResponse buildErrorResponse(HttpStatus status, String message, WebRequest request) {
        return ErrorResponse.of(status, message, request.getDescription(false).replaceFirst("^uri=", ""));
    }
}

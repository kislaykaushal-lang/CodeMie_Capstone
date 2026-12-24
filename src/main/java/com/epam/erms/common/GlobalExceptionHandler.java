package com.epam.erms.common;

import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {
    private static final Logger LOG = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(ApiException.class)
    public ResponseEntity<Object> api(ApiException ex) {
        return body(ex.getStatus(), ex.getMessage(), ex.getViolations());
    }

    @ExceptionHandler({OptimisticLockingFailureException.class, DataIntegrityViolationException.class})
    public ResponseEntity<Object> conflict(Exception ex) {
        return body(HttpStatus.CONFLICT, "The request conflicts with the current state", List.of());
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Object> unexpected(Exception ex) {
        LOG.error("Unhandled error: {}", ex.getClass().getName());
        return body(HttpStatus.INTERNAL_SERVER_ERROR, "Unexpected error", List.of());
    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException ex,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        List<Violation> violations = ex.getBindingResult().getFieldErrors().stream()
                .map(e -> new Violation(null, e.getField(), e.getDefaultMessage()))
                .toList();
        return body(status, "Validation failed", violations);
    }

    @Override
    protected ResponseEntity<Object> handleExceptionInternal(Exception ex, Object ignored, HttpHeaders headers,
            HttpStatusCode status, WebRequest request) {
        return body(status, "Request could not be processed", List.of());
    }

    private ResponseEntity<Object> body(HttpStatusCode status, String message, List<Violation> violations) {
        return ResponseEntity.status(status)
                .body(new ErrorResponse(status.value(), message, violations, MDC.get("correlationId")));
    }
}

package com.epam.erms.common;

import java.util.List;
import org.springframework.http.HttpStatus;

public class ApiException extends RuntimeException {
    private final HttpStatus status;
    private final transient List<Violation> violations;

    public ApiException(HttpStatus status, String message, List<Violation> violations) {
        super(message);
        this.status = status;
        this.violations = violations;
    }

    public HttpStatus getStatus() {
        return status;
    }

    public List<Violation> getViolations() {
        return violations;
    }

    public static ApiException badRequest(String message) {
        return new ApiException(HttpStatus.BAD_REQUEST, message, List.of());
    }

    public static ApiException violations(List<Violation> violations) {
        return new ApiException(HttpStatus.BAD_REQUEST, "Validation failed", violations);
    }

    public static ApiException unauthorized() {
        return new ApiException(HttpStatus.UNAUTHORIZED, "Invalid credentials", List.of());
    }

    public static ApiException forbidden() {
        return new ApiException(HttpStatus.FORBIDDEN, "Access denied", List.of());
    }

    public static ApiException notFound(String what) {
        return new ApiException(HttpStatus.NOT_FOUND, what + " not found", List.of());
    }

    public static ApiException conflict(String message) {
        return new ApiException(HttpStatus.CONFLICT, message, List.of());
    }
}

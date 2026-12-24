package com.epam.erms.common;

public record Violation(Long lineItemId, String rule, String message) {
}

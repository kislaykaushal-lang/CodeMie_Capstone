package com.epam.erms.common;

import java.util.List;

public record ErrorResponse(int status, String message, List<Violation> violations, String correlationId) {
}

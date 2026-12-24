package com.epam.elms.service;

public record LeaveEvent(Long requestId, Long employeeId, String type, boolean notifyEmployee, boolean notifyManager) {
}

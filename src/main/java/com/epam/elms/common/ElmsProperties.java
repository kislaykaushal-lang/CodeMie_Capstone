package com.epam.elms.common;

import org.springframework.boot.context.properties.ConfigurationProperties;
import java.util.List;

@ConfigurationProperties("elms")
public record ElmsProperties(String zone, Security security, Bootstrap bootstrap, Seed seed) {
    public record Security(int tokenTtlMinutes, int maxFailedAttempts, int lockMinutes) {
    }

    public record Bootstrap(String adminEmail, String adminPassword) {
    }

    public record Seed(List<LeaveTypeRequest> leaveTypes) {
    }
}

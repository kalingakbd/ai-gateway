package io.kbd.aigateway.security.scanner;

public record Violation(
        String detectorName,
        ViolationSeverity severity,
        String message
) {}

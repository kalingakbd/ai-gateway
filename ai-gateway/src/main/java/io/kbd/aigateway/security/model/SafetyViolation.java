package io.kbd.aigateway.security.model;

public record SafetyViolation(
        String checkType,
        String severity,
        String detail
) {}

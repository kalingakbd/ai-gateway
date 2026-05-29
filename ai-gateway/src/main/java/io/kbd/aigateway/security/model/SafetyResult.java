package io.kbd.aigateway.security.model;

import java.util.List;

public record SafetyResult(
        boolean passed,
        List<SafetyViolation> violations
) {
    public static SafetyResult ok() {
        return new SafetyResult(true, List.of());
    }

    public static SafetyResult failed(List<SafetyViolation> violations) {
        return new SafetyResult(false, violations);
    }
}

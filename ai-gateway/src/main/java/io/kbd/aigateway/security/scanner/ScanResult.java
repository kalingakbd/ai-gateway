package io.kbd.aigateway.security.scanner;

import java.util.List;

public record ScanResult(
        boolean passed,
        List<Violation> violations
) {
    public static ScanResult ok() {
        return new ScanResult(true, List.of());
    }

    public static ScanResult blocked(List<Violation> violations) {
        return new ScanResult(false, violations);
    }
}

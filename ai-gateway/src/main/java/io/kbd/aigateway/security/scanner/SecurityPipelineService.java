package io.kbd.aigateway.security.scanner;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class SecurityPipelineService {

    private final List<AiSecurityScanner> scanners;

    public ScanResult scan(ScanRequest request) {
        List<Violation> allViolations = new ArrayList<>();
        for (AiSecurityScanner scanner : scanners) {
            ScanResult result = scanner.scan(request);
            if (!result.passed()) {
                allViolations.addAll(result.violations());
            }
        }
        return allViolations.isEmpty() ? ScanResult.ok() : ScanResult.blocked(allViolations);
    }
}

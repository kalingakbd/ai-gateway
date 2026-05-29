package io.kbd.aigateway.security.scanner.trufflehog;

import io.kbd.aigateway.security.scanner.AiSecurityScanner;
import io.kbd.aigateway.security.scanner.ScanRequest;
import io.kbd.aigateway.security.scanner.ScanResult;
import io.kbd.aigateway.security.scanner.Violation;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.List;

@Slf4j
@RequiredArgsConstructor
public class SecretScanner implements AiSecurityScanner {

    private final List<TruffleHogClient> clients;
    private final SecretScannerProperties properties;

    @Override
    public ScanResult scan(ScanRequest request) {
        List<String> textsToScan = request.messages().stream()
                .filter(m -> !"system".equals(m.role()) || properties.isScanSystemMessages())
                .map(m -> m.content())
                .filter(c -> c != null && !c.isBlank())
                .toList();

        List<Violation> violations = new ArrayList<>();
        for (String text : textsToScan) {
            for (TruffleHogClient client : clients) {
                List<Violation> found = client.scan(text);
                if (!found.isEmpty()) {
                    log.warn("Secret detected in message for tenant {}: {} violation(s)",
                            request.tenantId(), found.size());
                    violations.addAll(found);
                }
            }
        }

        return violations.isEmpty() ? ScanResult.ok() : ScanResult.blocked(violations);
    }
}

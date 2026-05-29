package io.kbd.aigateway.security.pipeline;

import io.kbd.aigateway.domain.model.GatewayRequest;
import io.kbd.aigateway.security.model.SafetyResult;
import io.kbd.aigateway.security.model.SafetyViolation;
import io.kbd.aigateway.security.scanner.ScanRequest;
import io.kbd.aigateway.security.scanner.ScanResult;
import io.kbd.aigateway.security.scanner.SecurityPipelineService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.stream.Collectors;

@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "aigateway.security.secret-scanning", name = "enabled", havingValue = "true")
public class TruffleHogCheck implements SafetyCheck {

    private final SecurityPipelineService securityPipelineService;

    @Override
    public SafetyResult check(GatewayRequest request) {
        ScanRequest scanRequest = new ScanRequest(request.getTenantId(), request.getMessages());
        ScanResult result = securityPipelineService.scan(scanRequest);

        if (!result.passed()) {
            log.warn("Secret scanning blocked request for tenant {}: {} violation(s)",
                    request.getTenantId(), result.violations().size());
            return SafetyResult.failed(result.violations().stream()
                    .map(v -> new SafetyViolation("TRUFFLEHOG", v.severity().name(), v.message()))
                    .collect(Collectors.toList()));
        }
        return SafetyResult.ok();
    }

    @Override
    public boolean isEnabled() { return true; }

    @Override
    public int order() { return 20; }

    @Override
    public String blockReason() { return "SECRET_DETECTED"; }
}

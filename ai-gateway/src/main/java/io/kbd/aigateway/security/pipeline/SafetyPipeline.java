package io.kbd.aigateway.security.pipeline;

import io.kbd.aigateway.domain.model.GatewayRequest;
import io.kbd.aigateway.security.SecurityBlockException;
import io.kbd.aigateway.security.model.SafetyResult;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.List;

@Slf4j
@Component
public class SafetyPipeline {

    private final List<SafetyCheck> checks;

    public SafetyPipeline(List<SafetyCheck> checks) {
        this.checks = checks.stream()
                .sorted(Comparator.comparingInt(SafetyCheck::order))
                .toList();
    }

    public void checkInput(GatewayRequest request) {
        for (SafetyCheck check : checks) {
            if (!check.isEnabled()) continue;

            SafetyResult result = check.check(request);
            if (!result.passed()) {
                SecurityBlockException ex = new SecurityBlockException(check.blockReason());
                log.warn("BLOCKED tenant={} check={} reason={} violations={} errorCode={}",
                        request.getTenantId(), check.getClass().getSimpleName(),
                        check.blockReason(), result.violations(), ex.getErrorCode());
                throw ex;
            }
        }
    }
}

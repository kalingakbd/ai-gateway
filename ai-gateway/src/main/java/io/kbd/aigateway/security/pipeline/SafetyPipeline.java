package io.kbd.aigateway.security.pipeline;

import io.kbd.aigateway.domain.model.GatewayRequest;
import io.kbd.aigateway.security.model.SafetyResult;
import io.kbd.aigateway.security.model.SafetyViolation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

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
                log.warn("Safety check {} blocked request for tenant {}: {}",
                        check.getClass().getSimpleName(), request.getTenantId(), result.violations());
                throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY,
                        "Content policy violation: " + summarize(result.violations()));
            }
        }
    }

    private String summarize(List<SafetyViolation> violations) {
        return violations.stream()
                .map(v -> v.checkType() + "/" + v.severity())
                .findFirst()
                .orElse("policy violation");
    }
}
